package edu.university.uemssrs.controller.api;

import edu.university.uemssrs.dto.mapper.EvidenceMapper;
import edu.university.uemssrs.dto.response.EvidenceResponse;
import edu.university.uemssrs.entity.CaseReport;
import edu.university.uemssrs.entity.Evidence;
import edu.university.uemssrs.entity.Report;
import edu.university.uemssrs.entity.ReportStatus;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.security.CaseAccessService;
import edu.university.uemssrs.security.ClientIpResolver;
import edu.university.uemssrs.security.CurrentUserService;
import edu.university.uemssrs.service.AuditEventService;
import edu.university.uemssrs.service.CaseReportService;
import edu.university.uemssrs.service.EvidenceService;
import edu.university.uemssrs.service.ReportService;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Restricted REST endpoints for secure evidence attachments, integrity verification, and downloads.
 */
@RestController
@RequestMapping("/api")
public class EvidenceApiController {

    private final EvidenceService evidenceService;
    private final ReportService reportService;
    private final CaseReportService caseReportService;
    private final AuditEventService auditEventService;
    private final CurrentUserService currentUserService;
    private final CaseAccessService caseAccessService;
    private final EvidenceMapper evidenceMapper;

    public EvidenceApiController(
            EvidenceService evidenceService,
            ReportService reportService,
            CaseReportService caseReportService,
            AuditEventService auditEventService,
            CurrentUserService currentUserService,
            CaseAccessService caseAccessService,
            EvidenceMapper evidenceMapper) {

        this.evidenceService = evidenceService;
        this.reportService = reportService;
        this.caseReportService = caseReportService;
        this.auditEventService = auditEventService;
        this.currentUserService = currentUserService;
        this.caseAccessService = caseAccessService;
        this.evidenceMapper = evidenceMapper;
    }

    @PostMapping(value = "/cases/{caseId}/evidence", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'INVESTIGATOR', 'DECISION_AUTHORITY', 'SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<EvidenceResponse> uploadCaseEvidence(
            @PathVariable UUID caseId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "description", required = false) String description,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        User officer = currentUserService.getRequiredUser(authentication);
        caseAccessService.requireCaseEvidenceDownloadAccess(caseId, officer, authentication);

        Evidence saved = evidenceService.attachCaseEvidence(caseId, officer.getId(), file, description);

        auditEventService.recordEvent(
                officer,
                "EVIDENCE_UPLOADED",
                "Evidence",
                saved.getId().toString(),
                "Uploaded evidence '" + saved.getOriginalFileName()
                        + "' (SHA-256: " + saved.getFileChecksum() + ") to case "
                        + saved.getSafeguardingCase().getCaseReference(),
                ClientIpResolver.resolve(httpRequest)
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(evidenceMapper.toResponse(saved));
    }

    @GetMapping("/cases/{caseId}/evidence")
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'INVESTIGATOR', 'DECISION_AUTHORITY', 'SYSTEM_ADMINISTRATOR', 'AUDITOR')")
    public ResponseEntity<List<EvidenceResponse>> listCaseEvidence(
            @PathVariable UUID caseId,
            Authentication authentication) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        caseAccessService.requireCaseReadAccess(caseId, currentUser, authentication);

        Map<UUID, Evidence> combined = new LinkedHashMap<>();
        for (Evidence ev : evidenceService.getEvidenceByCase(caseId)) {
            combined.put(ev.getId(), ev);
        }
        for (CaseReport link : caseReportService.getReportsLinkedToCase(caseId)) {
            if (link.getReport() != null) {
                for (Evidence ev : evidenceService.getEvidenceByReport(link.getReport().getId())) {
                    combined.putIfAbsent(ev.getId(), ev);
                }
            }
        }

        List<EvidenceResponse> result = combined.values().stream()
                .map(evidenceMapper::toResponse)
                .toList();
        return ResponseEntity.ok(result);
    }

    @PostMapping(value = "/reports/{reportId}/evidence", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<EvidenceResponse> uploadReportEvidence(
            @PathVariable UUID reportId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "description", required = false) String description,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        boolean isStaff = currentUserService.isStaff(authentication);
        Report report = reportService.findById(reportId);

        boolean isOwner = !report.isAnonymous()
                && report.getReporter() != null
                && currentUser.getId().equals(report.getReporter().getId());

        if (!isStaff && !isOwner) {
            throw new AccessDeniedException("You do not have permission to attach evidence to this report.");
        }
        if (!isStaff && report.getStatus() != ReportStatus.SUBMITTED && report.getStatus() != ReportStatus.UNDER_REVIEW) {
            throw new IllegalArgumentException("Evidence can only be attached by the reporter while report is under intake review.");
        }

        Evidence saved = evidenceService.attachReportEvidence(reportId, currentUser.getId(), file, description);

        if (report.isAnonymous()) {
            auditEventService.recordAnonymousEvent(
                    "ANONYMOUS_EVIDENCE_UPLOADED",
                    "Evidence",
                    saved.getId().toString(),
                    "Uploaded evidence '" + saved.getOriginalFileName() + "' to anonymous report " + report.getReportReference()
            );
        } else {
            auditEventService.recordEvent(
                    currentUser,
                    "EVIDENCE_UPLOADED",
                    "Evidence",
                    saved.getId().toString(),
                    "Uploaded evidence '" + saved.getOriginalFileName()
                            + "' (SHA-256: " + saved.getFileChecksum() + ") to report " + report.getReportReference(),
                    ClientIpResolver.resolve(httpRequest)
            );
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(evidenceMapper.toResponse(saved));
    }

    @PostMapping(value = "/reports/anonymous/{reportReference}/evidence", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<EvidenceResponse> uploadAnonymousReportEvidence(
            @PathVariable String reportReference,
            @RequestParam("trackingCode") String trackingCode,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "description", required = false) String description) {

        Report report = reportService.verifyAnonymousReportAccess(reportReference, trackingCode);
        if (report.getStatus() == ReportStatus.CLOSED) {
            throw new IllegalArgumentException("Evidence cannot be attached to a closed report.");
        }

        Evidence saved = evidenceService.attachReportEvidence(report.getId(), null, file, description);
        auditEventService.recordAnonymousEvent(
                "ANONYMOUS_EVIDENCE_UPLOADED",
                "Evidence",
                saved.getId().toString(),
                "Uploaded evidence '" + saved.getOriginalFileName() + "' to anonymous report " + report.getReportReference()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(evidenceMapper.toResponse(saved));
    }

    @GetMapping("/reports/{reportId}/evidence")
    public ResponseEntity<List<EvidenceResponse>> listReportEvidence(
            @PathVariable UUID reportId,
            Authentication authentication) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        boolean isStaff = currentUserService.isStaff(authentication);
        Report report = reportService.findById(reportId);

        boolean isOwner = !report.isAnonymous()
                && report.getReporter() != null
                && currentUser.getId().equals(report.getReporter().getId());

        if (!isStaff && !isOwner) {
            throw new AccessDeniedException("You do not have permission to view evidence for this report.");
        }

        List<EvidenceResponse> items = evidenceService.getEvidenceByReport(reportId)
                .stream()
                .map(evidenceMapper::toResponse)
                .toList();
        return ResponseEntity.ok(items);
    }

    @GetMapping("/evidence/{evidenceId}")
    public ResponseEntity<EvidenceResponse> getEvidenceMetadata(
            @PathVariable UUID evidenceId,
            Authentication authentication) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        Evidence evidence = evidenceService.findById(evidenceId);
        verifyEvidenceReadAccess(evidence, currentUser, authentication);

        return ResponseEntity.ok(evidenceMapper.toResponse(evidence));
    }

    @GetMapping("/evidence/{evidenceId}/download")
    public ResponseEntity<Resource> downloadEvidence(
            @PathVariable UUID evidenceId,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        Evidence evidence = evidenceService.findById(evidenceId);
        verifyEvidenceDownloadAccess(evidence, currentUser, authentication);

        Resource resource = evidenceService.loadEvidenceResource(evidence);

        auditEventService.recordEvent(
                currentUser,
                "EVIDENCE_DOWNLOADED",
                "Evidence",
                evidence.getId().toString(),
                "Downloaded evidence file '" + evidence.getOriginalFileName() + "'",
                ClientIpResolver.resolve(httpRequest)
        );

        ContentDisposition contentDisposition = ContentDisposition.attachment()
                .filename(evidence.getOriginalFileName(), StandardCharsets.UTF_8)
                .build();

        MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
        try {
            mediaType = MediaType.parseMediaType(evidence.getContentType());
        } catch (IllegalArgumentException ignored) {
            // Fall back to octet-stream when stored MIME type cannot be parsed.
        }

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(resource);
    }

    @PostMapping("/evidence/{evidenceId}/archive")
    @PreAuthorize("hasAnyRole('CASE_MANAGER', 'SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<EvidenceResponse> archiveEvidence(
            @PathVariable UUID evidenceId,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        User officer = currentUserService.getRequiredUser(authentication);
        Evidence archived = evidenceService.archiveEvidence(evidenceId);

        auditEventService.recordEvent(
                officer,
                "EVIDENCE_ARCHIVED",
                "Evidence",
                archived.getId().toString(),
                "Archived evidence '" + archived.getOriginalFileName() + "'",
                ClientIpResolver.resolve(httpRequest)
        );

        return ResponseEntity.ok(evidenceMapper.toResponse(archived));
    }

    private void verifyEvidenceReadAccess(Evidence evidence, User currentUser, Authentication authentication) {
        if (evidence.getSafeguardingCase() != null) {
            caseAccessService.requireCaseReadAccess(
                    evidence.getSafeguardingCase().getId(),
                    currentUser,
                    authentication
            );
            return;
        }
        if (evidence.getReport() != null) {
            Report report = evidence.getReport();
            boolean isOwner = !report.isAnonymous()
                    && report.getReporter() != null
                    && currentUser.getId().equals(report.getReporter().getId());
            if (isOwner || caseAccessService.isGlobalCaseViewer(authentication)) {
                return;
            }
            for (CaseReport link : caseReportService.getCasesAssociatedWithReport(report.getId())) {
                try {
                    caseAccessService.requireCaseReadAccess(
                            link.getSafeguardingCase().getId(),
                            currentUser,
                            authentication
                    );
                    return;
                } catch (AccessDeniedException ignored) {
                    // Continue checking remaining linked cases.
                }
            }
        }
        throw new AccessDeniedException("You do not have permission to access this evidence record.");
    }

    private void verifyEvidenceDownloadAccess(Evidence evidence, User currentUser, Authentication authentication) {
        if (evidence.getSafeguardingCase() != null) {
            caseAccessService.requireCaseEvidenceDownloadAccess(
                    evidence.getSafeguardingCase().getId(),
                    currentUser,
                    authentication
            );
            return;
        }
        if (evidence.getReport() != null) {
            Report report = evidence.getReport();
            boolean isOwner = !report.isAnonymous()
                    && report.getReporter() != null
                    && currentUser.getId().equals(report.getReporter().getId());
            if (isOwner || caseAccessService.isGlobalCaseHandler(authentication)) {
                return;
            }
            for (CaseReport link : caseReportService.getCasesAssociatedWithReport(report.getId())) {
                try {
                    caseAccessService.requireCaseEvidenceDownloadAccess(
                            link.getSafeguardingCase().getId(),
                            currentUser,
                            authentication
                    );
                    return;
                } catch (AccessDeniedException ignored) {
                    // Continue checking remaining linked cases.
                }
            }
        }
        throw new AccessDeniedException("You do not have permission to download this evidence file.");
    }
}
