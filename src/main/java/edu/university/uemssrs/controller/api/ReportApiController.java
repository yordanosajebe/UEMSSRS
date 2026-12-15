package edu.university.uemssrs.controller.api;

import edu.university.uemssrs.dto.request.SubmitReportRequest;
import edu.university.uemssrs.dto.request.UpdateReportRequest;
import edu.university.uemssrs.dto.request.UpdateReportStatusRequest;
import edu.university.uemssrs.dto.response.PageResponse;
import edu.university.uemssrs.dto.response.ReportResponse;
import edu.university.uemssrs.dto.response.ReportTrackingResponse;
import edu.university.uemssrs.entity.ReportStatus;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.security.ClientIpResolver;
import edu.university.uemssrs.security.CurrentUserService;
import edu.university.uemssrs.service.ReportService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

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

import java.util.UUID;

/**
 * REST endpoints for anonymous and confidential identified reporting,
 * status tracking, and officer intake triage.
 */
@RestController
@RequestMapping("/api/reports")
public class ReportApiController {

    private static final int MAX_PAGE_SIZE = 50;

    private final ReportService reportService;
    private final CurrentUserService currentUserService;

    public ReportApiController(
            ReportService reportService,
            CurrentUserService currentUserService) {

        this.reportService = reportService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public ResponseEntity<PageResponse<ReportResponse>> getMyReports(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        Pageable pageable = buildPageable(page, size);

        Page<ReportResponse> reports = reportService.getReportResponsesByReporter(
                currentUser.getId(),
                pageable
        );

        return ResponseEntity.ok(new PageResponse<>(reports));
    }

    @GetMapping("/all")
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'INVESTIGATOR', 'DECISION_AUTHORITY', 'SYSTEM_ADMINISTRATOR', 'AUDITOR')")
    public ResponseEntity<PageResponse<ReportResponse>> getAllReportsForOfficers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) ReportStatus status,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) Boolean anonymousOnly,
            @RequestParam(required = false) String keyword) {

        Pageable pageable = buildPageable(page, size);
        Page<ReportResponse> reports;

        if (keyword != null && !keyword.isBlank()) {
            reports = reportService.searchReportResponsesForOfficer(keyword, pageable);
        } else if (Boolean.TRUE.equals(anonymousOnly)) {
            reports = reportService.getAnonymousReportResponsesForOfficer(pageable);
        } else if (status != null) {
            reports = reportService.getReportResponsesByStatusForOfficer(status, pageable);
        } else if (categoryId != null) {
            reports = reportService.getReportResponsesByCategoryForOfficer(categoryId, pageable);
        } else {
            reports = reportService.getAllReportResponsesForOfficer(pageable);
        }

        return ResponseEntity.ok(new PageResponse<>(reports));
    }

    @GetMapping("/{reportId}")
    public ResponseEntity<ReportResponse> getReport(
            @PathVariable UUID reportId,
            Authentication authentication) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        boolean isStaff = currentUserService.isStaff(authentication);

        ReportResponse report = reportService.getReportResponseForUser(
                reportId,
                currentUser.getId(),
                isStaff
        );

        return ResponseEntity.ok(report);
    }

    @GetMapping("/reference/{reportReference}")
    public ResponseEntity<ReportResponse> getReportByReference(
            @PathVariable String reportReference,
            Authentication authentication) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        boolean isStaff = currentUserService.isStaff(authentication);

        ReportResponse report = reportService.getReportResponseByReferenceForUser(
                reportReference,
                currentUser.getId(),
                isStaff
        );

        return ResponseEntity.ok(report);
    }

    @PostMapping
    public ResponseEntity<ReportResponse> submitReport(
            @Valid @RequestBody SubmitReportRequest request,
            Authentication authentication) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        ReportResponse created = reportService.submitReport(request, currentUser.getId());

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/anonymous")
    public ResponseEntity<ReportResponse> submitAnonymousReport(
            @Valid @RequestBody SubmitReportRequest request) {

        ReportResponse created = reportService.submitAnonymousReport(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/public")
    public ResponseEntity<ReportResponse> submitPublicReport(
            @Valid @RequestBody SubmitReportRequest request,
            HttpServletRequest httpRequest) {

        String clientIp = request.isAnonymous() ? null : ClientIpResolver.resolve(httpRequest);
        ReportResponse created = reportService.submitPublicReport(request, clientIp);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/track")
    public ResponseEntity<ReportTrackingResponse> trackAnonymousReport(
            @RequestParam String reference,
            @RequestParam String trackingCode) {

        return ResponseEntity.ok(reportService.trackAnonymousReport(reference, trackingCode));
    }

    @PutMapping("/{reportId}")
    public ResponseEntity<ReportResponse> updateReport(
            @PathVariable UUID reportId,
            @Valid @RequestBody UpdateReportRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        boolean isOfficer = currentUserService.isStaff(authentication);

        ReportResponse updated = reportService.updateReportForUser(
                reportId,
                request,
                currentUser.getId(),
                isOfficer,
                ClientIpResolver.resolve(httpRequest)
        );

        return ResponseEntity.ok(updated);
    }

    @PatchMapping("/{reportId}/status")
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<ReportResponse> updateReportStatus(
            @PathVariable UUID reportId,
            @Valid @RequestBody UpdateReportStatusRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        User officer = currentUserService.getRequiredUser(authentication);
        ReportResponse updated = reportService.updateReportStatusForOfficer(
                reportId,
                request.getNewStatus(),
                request.getChangeReason(),
                officer.getId(),
                ClientIpResolver.resolve(httpRequest)
        );

        return ResponseEntity.ok(updated);
    }

    @GetMapping("/{reportId}/follow-up-messages")
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'INVESTIGATOR', 'DECISION_AUTHORITY', 'SYSTEM_ADMINISTRATOR', 'AUDITOR')")
    public ResponseEntity<java.util.List<ReportTrackingResponse.TrackingMessageSummary>> getFollowUpMessages(
            @PathVariable UUID reportId) {
        return ResponseEntity.ok(reportService.getFollowUpMessages(reportId));
    }

    @PostMapping("/{reportId}/follow-up-messages")
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'INVESTIGATOR', 'DECISION_AUTHORITY', 'SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<ReportTrackingResponse.TrackingMessageSummary> replyToReporterFollowUp(
            @PathVariable UUID reportId,
            @RequestBody java.util.Map<String, String> body,
            Authentication authentication) {
        User officer = currentUserService.getRequiredUser(authentication);
        String msg = body != null ? body.get("message") : null;
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reportService.addOfficerFollowUpReply(reportId, officer.getId(), msg));
    }

    private Pageable buildPageable(int page, int size) {
        return PageRequest.of(
                Math.max(page, 0),
                Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "submittedAt")
        );
    }
}
