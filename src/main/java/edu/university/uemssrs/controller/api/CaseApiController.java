package edu.university.uemssrs.controller.api;

import edu.university.uemssrs.dto.mapper.CaseReportMapper;
import edu.university.uemssrs.dto.mapper.CaseStatusHistoryMapper;
import edu.university.uemssrs.dto.mapper.SafeguardingCaseMapper;
import edu.university.uemssrs.dto.request.ChangeCaseStatusRequest;
import edu.university.uemssrs.dto.request.CreateCaseFromReportRequest;
import edu.university.uemssrs.dto.request.CreateCaseRequest;
import edu.university.uemssrs.dto.request.LinkReportToCaseRequest;
import edu.university.uemssrs.dto.request.UpdateCaseRequest;
import edu.university.uemssrs.dto.response.CaseReportResponse;
import edu.university.uemssrs.dto.response.CaseResponse;
import edu.university.uemssrs.dto.response.CaseStatusHistoryResponse;
import edu.university.uemssrs.dto.response.PageResponse;
import edu.university.uemssrs.dto.response.ReportTrackingResponse;
import edu.university.uemssrs.entity.CaseAssignment;
import edu.university.uemssrs.entity.CaseReport;
import edu.university.uemssrs.entity.CaseStatus;
import edu.university.uemssrs.entity.CaseStatusHistory;
import edu.university.uemssrs.entity.NotificationType;
import edu.university.uemssrs.entity.Report;
import edu.university.uemssrs.entity.ReportStatus;
import edu.university.uemssrs.entity.SafeguardingCase;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.security.CaseAccessService;
import edu.university.uemssrs.security.ClientIpResolver;
import edu.university.uemssrs.security.CurrentUserService;
import edu.university.uemssrs.service.AuditEventService;
import edu.university.uemssrs.service.CaseAssignmentService;
import edu.university.uemssrs.service.CaseReportService;
import edu.university.uemssrs.service.CaseStatusHistoryService;
import edu.university.uemssrs.service.NotificationService;
import edu.university.uemssrs.service.ReportService;
import edu.university.uemssrs.service.SafeguardingCaseService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Restricted REST endpoints for safeguarding case management, case references,
 * report linkage, and case lifecycle status transitions.
 */
@RestController
@RequestMapping("/api/cases")
public class CaseApiController {

    private static final int MAX_PAGE_SIZE = 50;

    private final SafeguardingCaseService safeguardingCaseService;
    private final CaseReportService caseReportService;
    private final CaseStatusHistoryService caseStatusHistoryService;
    private final ReportService reportService;
    private final NotificationService notificationService;
    private final AuditEventService auditEventService;
    private final CurrentUserService currentUserService;
    private final CaseAccessService caseAccessService;
    private final SafeguardingCaseMapper caseMapper;
    private final CaseReportMapper caseReportMapper;
    private final CaseStatusHistoryMapper statusHistoryMapper;
    private CaseAssignmentService caseAssignmentService;

    public CaseApiController(
            SafeguardingCaseService safeguardingCaseService,
            CaseReportService caseReportService,
            CaseStatusHistoryService caseStatusHistoryService,
            ReportService reportService,
            NotificationService notificationService,
            AuditEventService auditEventService,
            CurrentUserService currentUserService,
            CaseAccessService caseAccessService,
            SafeguardingCaseMapper caseMapper,
            CaseReportMapper caseReportMapper,
            CaseStatusHistoryMapper statusHistoryMapper) {

        this.safeguardingCaseService = safeguardingCaseService;
        this.caseReportService = caseReportService;
        this.caseStatusHistoryService = caseStatusHistoryService;
        this.reportService = reportService;
        this.notificationService = notificationService;
        this.auditEventService = auditEventService;
        this.currentUserService = currentUserService;
        this.caseAccessService = caseAccessService;
        this.caseMapper = caseMapper;
        this.caseReportMapper = caseReportMapper;
        this.statusHistoryMapper = statusHistoryMapper;
    }

    @Autowired(required = false)
    public void setCaseAssignmentService(ObjectProvider<CaseAssignmentService> provider) {
        this.caseAssignmentService = provider == null ? null : provider.getIfAvailable();
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'INVESTIGATOR', 'DECISION_AUTHORITY', 'SYSTEM_ADMINISTRATOR', 'AUDITOR')")
    public ResponseEntity<PageResponse<CaseResponse>> listCases(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) CaseStatus status,
            @RequestParam(required = false) String keyword) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Page<SafeguardingCase> cases;
        if (caseAccessService.isInvestigatorOnly(authentication)) {
            cases = safeguardingCaseService.getAssignedCasesForUser(currentUser.getId(), pageable);
        } else if (keyword != null && !keyword.isBlank()) {
            cases = safeguardingCaseService.searchCases(keyword, pageable);
        } else if (status != null) {
            cases = safeguardingCaseService.getCasesByStatus(status, pageable);
        } else {
            cases = safeguardingCaseService.getAllCases(pageable);
        }

        return ResponseEntity.ok(new PageResponse<>(cases.map(this::enrichCaseResponse)));
    }

    @GetMapping("/my-assigned")
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'INVESTIGATOR', 'DECISION_AUTHORITY', 'SYSTEM_ADMINISTRATOR', 'AUDITOR')")
    public ResponseEntity<PageResponse<CaseResponse>> listMyAssignedCases(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Page<SafeguardingCase> cases = safeguardingCaseService.getAssignedCasesForUser(currentUser.getId(), pageable);
        return ResponseEntity.ok(new PageResponse<>(cases.map(this::enrichCaseResponse)));
    }

    @PostMapping("/track")
    public ResponseEntity<ReportTrackingResponse> trackByBody(@RequestBody Map<String, String> body) {
        String reference = body != null ? body.getOrDefault("caseReference", body.get("reference")) : null;
        String secret = body != null ? body.getOrDefault("trackingSecret", body.get("trackingCode")) : null;
        return ResponseEntity.ok(reportService.trackAnonymousReport(reference, secret));
    }

    @PostMapping("/track/messages")
    public ResponseEntity<ReportTrackingResponse> postFollowUpByBody(@RequestBody Map<String, String> body) {
        String reference = body != null ? body.getOrDefault("caseReference", body.get("reference")) : null;
        String secret = body != null ? body.getOrDefault("trackingSecret", body.get("trackingCode")) : null;
        String message = body != null ? body.get("message") : null;
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reportService.addTrackingFollowUpMessage(reference, secret, message));
    }

    @GetMapping("/{caseId}")
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'INVESTIGATOR', 'DECISION_AUTHORITY', 'SYSTEM_ADMINISTRATOR', 'AUDITOR')")
    public ResponseEntity<CaseResponse> getCase(
            @PathVariable UUID caseId,
            Authentication authentication) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        caseAccessService.requireCaseReadAccess(caseId, currentUser, authentication);

        SafeguardingCase safeguardingCase = safeguardingCaseService.findById(caseId);
        return ResponseEntity.ok(enrichCaseResponse(safeguardingCase));
    }

    @GetMapping("/reference/{caseReference}")
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'INVESTIGATOR', 'DECISION_AUTHORITY', 'SYSTEM_ADMINISTRATOR', 'AUDITOR')")
    public ResponseEntity<CaseResponse> getCaseByReference(
            @PathVariable String caseReference,
            Authentication authentication) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        SafeguardingCase safeguardingCase = safeguardingCaseService.findByCaseReference(caseReference);
        caseAccessService.requireCaseReadAccess(safeguardingCase.getId(), currentUser, authentication);

        return ResponseEntity.ok(enrichCaseResponse(safeguardingCase));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<CaseResponse> createCase(
            @Valid @RequestBody CreateCaseRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        User officer = currentUserService.getRequiredUser(authentication);
        SafeguardingCase created = safeguardingCaseService.createCase(
                request.getCaseReference(),
                request.getTitle(),
                request.getSummary()
        );

        auditEventService.recordEvent(
                officer,
                "CASE_CREATED",
                "SafeguardingCase",
                created.getId().toString(),
                "Created safeguarding case with reference: " + created.getCaseReference(),
                ClientIpResolver.resolve(httpRequest)
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(enrichCaseResponse(created));
    }

    private CaseResponse enrichCaseResponse(SafeguardingCase safeguardingCase) {
        CaseResponse response = caseMapper.toResponse(safeguardingCase);
        if (response == null || safeguardingCase.getId() == null) {
            return response;
        }

        if (caseAssignmentService != null) {
            List<CaseAssignment> active = caseAssignmentService.getActiveAssignmentsByCase(safeguardingCase.getId());
            if (!active.isEmpty() && active.getFirst().getAssignedUser() != null) {
                User officer = active.getFirst().getAssignedUser();
                response.setAssignedOfficerId(officer.getId());
                response.setAssignedUsername(officer.getUsername());
                String fullName = ((officer.getFirstName() != null ? officer.getFirstName() : "")
                        + " "
                        + (officer.getLastName() != null ? officer.getLastName() : "")).trim();
                response.setAssignedOfficerName(fullName.isBlank() ? officer.getUsername() : fullName);
            }
        }

        List<CaseReport> linked = caseReportService.getReportsLinkedToCase(safeguardingCase.getId());
        if (!linked.isEmpty() && linked.getFirst().getReport() != null) {
            Report report = linked.getFirst().getReport();
            response.setLinkedReportId(report.getId());
            response.setLinkedReportReference(report.getReportReference());
            if (report.getCategory() != null) {
                response.setCategoryName(report.getCategory().getName());
            }
            response.setPriority(report.getPriority() != null ? report.getPriority() : "Medium");
            response.setLocation(report.getLocation());
            response.setAnonymous(report.isAnonymous());

            if (!report.isAnonymous()) {
                Map<String, String> reporterMap = new LinkedHashMap<>();
                if (report.getReporter() != null) {
                    User rep = report.getReporter();
                    response.setReporterId(rep.getId());
                    String repName = ((rep.getFirstName() != null ? rep.getFirstName() : "")
                            + " "
                            + (rep.getLastName() != null ? rep.getLastName() : "")).trim();
                    reporterMap.put("name", repName.isBlank() ? rep.getUsername() : repName);
                    reporterMap.put("email", rep.getEmail());
                    reporterMap.put("role", report.getContactAffiliation() != null ? report.getContactAffiliation() : "University Member");
                    reporterMap.put("phone", report.getContactPhone() != null ? report.getContactPhone() : "");
                } else {
                    reporterMap.put("name", report.getContactName() != null ? report.getContactName() : "Confidential Reporter");
                    reporterMap.put("email", report.getContactEmail() != null ? report.getContactEmail() : "");
                    reporterMap.put("phone", report.getContactPhone() != null ? report.getContactPhone() : "");
                    reporterMap.put("role", report.getContactAffiliation() != null ? report.getContactAffiliation() : "University Member");
                }
                response.setReporter(reporterMap);
            }
        }

        return response;
    }

    @PostMapping("/from-report/{reportId}")
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<CaseResponse> createCaseFromReport(
            @PathVariable UUID reportId,
            @Valid @RequestBody CreateCaseFromReportRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        User officer = currentUserService.getRequiredUser(authentication);
        Report report = reportService.findById(reportId);

        String caseReference = (request.getCaseReference() == null || request.getCaseReference().isBlank())
                ? safeguardingCaseService.generateUniqueCaseReference()
                : request.getCaseReference().trim();
        String title = (request.getTitle() == null || request.getTitle().isBlank())
                ? report.getTitle()
                : request.getTitle().trim();
        String summary = (request.getSummary() == null || request.getSummary().isBlank())
                ? report.getDescription()
                : request.getSummary().trim();

        SafeguardingCase created = safeguardingCaseService.createCase(caseReference, title, summary);
        caseReportService.linkReportToCase(
                created.getId(),
                report.getId(),
                officer.getId(),
                request.getLinkingReason()
        );

        if (report.getStatus() == ReportStatus.SUBMITTED || report.getStatus() == ReportStatus.UNDER_REVIEW) {
            reportService.updateReportStatus(report.getId(), ReportStatus.ACCEPTED);
        }

        String clientIp = ClientIpResolver.resolve(httpRequest);
        auditEventService.recordEvent(
                officer,
                "CASE_CREATED",
                "SafeguardingCase",
                created.getId().toString(),
                "Opened case " + created.getCaseReference() + " from report " + report.getReportReference(),
                clientIp
        );
        auditEventService.recordEvent(
                officer,
                "REPORT_LINKED_TO_CASE",
                "CaseReport",
                created.getId().toString(),
                "Linked report " + report.getReportReference() + " to case " + created.getCaseReference(),
                clientIp
        );

        if (!report.isAnonymous() && report.getReporter() != null) {
            notificationService.createNotification(
                    report.getReporter().getId(),
                    "Safeguarding Case Opened (" + created.getCaseReference() + ")",
                    "Your report (" + report.getReportReference() + ") has been accepted into safeguarding case " + created.getCaseReference() + ".",
                    NotificationType.STATUS_UPDATED
            );
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(enrichCaseResponse(created));
    }

    @PutMapping("/{caseId}")
    @PreAuthorize("hasAnyRole('CASE_MANAGER', 'SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<CaseResponse> updateCase(
            @PathVariable UUID caseId,
            @Valid @RequestBody UpdateCaseRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        User officer = currentUserService.getRequiredUser(authentication);
        SafeguardingCase updated = safeguardingCaseService.updateCaseDetails(
                caseId,
                request.getTitle(),
                request.getSummary()
        );

        auditEventService.recordEvent(
                officer,
                "CASE_UPDATED",
                "SafeguardingCase",
                updated.getId().toString(),
                "Updated case details for " + updated.getCaseReference(),
                ClientIpResolver.resolve(httpRequest)
        );

        return ResponseEntity.ok(caseMapper.toResponse(updated));
    }

    @PatchMapping("/{caseId}/status")
    @PreAuthorize("hasAnyRole('CASE_MANAGER', 'DECISION_AUTHORITY', 'SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<CaseStatusHistoryResponse> changeCaseStatus(
            @PathVariable UUID caseId,
            @Valid @RequestBody ChangeCaseStatusRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        User officer = currentUserService.getRequiredUser(authentication);
        CaseStatusHistory history = caseStatusHistoryService.changeCaseStatus(
                caseId,
                request.getNewStatus(),
                officer.getId(),
                request.getChangeReason()
        );

        SafeguardingCase safeguardingCase = history.getSafeguardingCase();
        auditEventService.recordEvent(
                officer,
                "CASE_STATUS_CHANGED",
                "SafeguardingCase",
                caseId.toString(),
                "Changed case " + safeguardingCase.getCaseReference()
                        + " status from " + history.getPreviousStatus()
                        + " to " + history.getNewStatus()
                        + ". Reason: " + history.getChangeReason(),
                ClientIpResolver.resolve(httpRequest)
        );

        notifyLinkedIdentifiedReporters(
                safeguardingCase,
                "Case Status Updated (" + safeguardingCase.getCaseReference() + ")",
                "Safeguarding case " + safeguardingCase.getCaseReference()
                        + " has transitioned to status " + history.getNewStatus() + "."
        );

        return ResponseEntity.ok(statusHistoryMapper.toResponse(history));
    }

    @GetMapping("/{caseId}/status-history")
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'INVESTIGATOR', 'DECISION_AUTHORITY', 'SYSTEM_ADMINISTRATOR', 'AUDITOR')")
    public ResponseEntity<List<CaseStatusHistoryResponse>> getCaseStatusHistory(
            @PathVariable UUID caseId,
            Authentication authentication) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        caseAccessService.requireCaseReadAccess(caseId, currentUser, authentication);

        List<CaseStatusHistoryResponse> history = caseStatusHistoryService.getCaseStatusHistory(caseId)
                .stream()
                .map(statusHistoryMapper::toResponse)
                .toList();
        return ResponseEntity.ok(history);
    }

    @PostMapping("/{caseId}/reports/{reportId}")
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<CaseReportResponse> linkReportToCase(
            @PathVariable UUID caseId,
            @PathVariable UUID reportId,
            @Valid @RequestBody LinkReportToCaseRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        User officer = currentUserService.getRequiredUser(authentication);
        CaseReport linked = caseReportService.linkReportToCase(
                caseId,
                reportId,
                officer.getId(),
                request.getLinkingReason()
        );

        auditEventService.recordEvent(
                officer,
                "REPORT_LINKED_TO_CASE",
                "CaseReport",
                linked.getId().toString(),
                "Linked report " + linked.getReport().getReportReference()
                        + " to case " + linked.getSafeguardingCase().getCaseReference(),
                ClientIpResolver.resolve(httpRequest)
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(caseReportMapper.toResponse(linked));
    }

    @GetMapping("/{caseId}/reports")
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'INVESTIGATOR', 'DECISION_AUTHORITY', 'SYSTEM_ADMINISTRATOR', 'AUDITOR')")
    public ResponseEntity<List<CaseReportResponse>> getReportsLinkedToCase(
            @PathVariable UUID caseId,
            Authentication authentication) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        caseAccessService.requireCaseReadAccess(caseId, currentUser, authentication);

        List<CaseReportResponse> linkedReports = caseReportService.getReportsLinkedToCase(caseId)
                .stream()
                .map(caseReportMapper::toResponse)
                .toList();
        return ResponseEntity.ok(linkedReports);
    }

    private void notifyLinkedIdentifiedReporters(
            SafeguardingCase safeguardingCase,
            String title,
            String message) {
        List<CaseReport> links = caseReportService.getReportsLinkedToCase(safeguardingCase.getId());
        links.stream()
                .map(CaseReport::getReport)
                .filter(r -> r != null && !r.isAnonymous() && r.getReporter() != null)
                .map(r -> r.getReporter().getId())
                .distinct()
                .forEach(reporterId -> notificationService.createNotification(
                        reporterId,
                        title,
                        message,
                        NotificationType.STATUS_UPDATED
                ));
    }
}
