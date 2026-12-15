package edu.university.uemssrs.controller.api;

import edu.university.uemssrs.dto.response.DashboardSummaryResponse;
import edu.university.uemssrs.entity.CaseStatus;
import edu.university.uemssrs.entity.ReportStatus;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.security.CurrentUserService;
import edu.university.uemssrs.service.NotificationService;
import edu.university.uemssrs.service.ReportService;
import edu.university.uemssrs.service.SafeguardingCaseService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * REST endpoints for reporter and safeguarding officer dashboard metrics.
 */
@RestController
public class DashboardApiController {

    private final ReportService reportService;
    private final SafeguardingCaseService safeguardingCaseService;
    private final NotificationService notificationService;
    private final CurrentUserService currentUserService;

    public DashboardApiController(
            ReportService reportService,
            SafeguardingCaseService safeguardingCaseService,
            NotificationService notificationService,
            CurrentUserService currentUserService) {

        this.reportService = reportService;
        this.safeguardingCaseService = safeguardingCaseService;
        this.notificationService = notificationService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/api/dashboard/summary")
    public ResponseEntity<DashboardSummaryResponse> getReporterSummary(Authentication authentication) {
        User user = currentUserService.getRequiredUser(authentication);
        UUID userId = user.getId();

        DashboardSummaryResponse summary = new DashboardSummaryResponse(
                reportService.countReportsByReporter(userId),
                reportService.countPendingReportsByReporter(userId),
                reportService.countInProgressReportsByReporter(userId),
                reportService.countResolvedReportsByReporter(userId),
                notificationService.countUnreadNotifications(userId)
        );
        return ResponseEntity.ok(summary);
    }

    @GetMapping("/api/dashboard/officer-summary")
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'INVESTIGATOR', 'DECISION_AUTHORITY', 'SYSTEM_ADMINISTRATOR', 'AUDITOR')")
    public ResponseEntity<Map<String, Long>> getOfficerSummary() {
        Map<String, Long> metrics = new LinkedHashMap<>();
        metrics.put("submittedReports", reportService.countReportsByStatus(ReportStatus.SUBMITTED));
        metrics.put("underReviewReports", reportService.countReportsByStatus(ReportStatus.UNDER_REVIEW));
        metrics.put("acceptedReports", reportService.countReportsByStatus(ReportStatus.ACCEPTED));
        metrics.put("referredReports", reportService.countReportsByStatus(ReportStatus.REFERRED));
        metrics.put("closedReports", reportService.countReportsByStatus(ReportStatus.CLOSED));
        metrics.put("anonymousReports", reportService.countAnonymousReports());
        metrics.put("totalCases", safeguardingCaseService.countAllCases());
        metrics.put("openCases", safeguardingCaseService.countCasesByStatus(CaseStatus.OPEN));
        metrics.put("underReviewCases", safeguardingCaseService.countCasesByStatus(CaseStatus.UNDER_REVIEW));
        metrics.put("investigationCases", safeguardingCaseService.countCasesByStatus(CaseStatus.INVESTIGATION));
        metrics.put("pendingDecisionCases", safeguardingCaseService.countCasesByStatus(CaseStatus.PENDING_DECISION));
        metrics.put("resolvedCases", safeguardingCaseService.countCasesByStatus(CaseStatus.RESOLVED));
        metrics.put("closedCases", safeguardingCaseService.countCasesByStatus(CaseStatus.CLOSED));
        return ResponseEntity.ok(metrics);
    }

    @GetMapping("/api/admin/dashboard")
    @PreAuthorize("hasRole('SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<Map<String, Long>> getAdminDashboardSummary() {
        long submitted = reportService.countReportsByStatus(ReportStatus.SUBMITTED);
        long underReviewReports = reportService.countReportsByStatus(ReportStatus.UNDER_REVIEW);
        long accepted = reportService.countReportsByStatus(ReportStatus.ACCEPTED);
        long referred = reportService.countReportsByStatus(ReportStatus.REFERRED);
        long closedReports = reportService.countReportsByStatus(ReportStatus.CLOSED);

        long openCases = safeguardingCaseService.countCasesByStatus(CaseStatus.OPEN);
        long underReviewCases = safeguardingCaseService.countCasesByStatus(CaseStatus.UNDER_REVIEW);
        long investigationCases = safeguardingCaseService.countCasesByStatus(CaseStatus.INVESTIGATION);
        long pendingDecisionCases = safeguardingCaseService.countCasesByStatus(CaseStatus.PENDING_DECISION);
        long resolvedCases = safeguardingCaseService.countCasesByStatus(CaseStatus.RESOLVED);
        long closedCases = safeguardingCaseService.countCasesByStatus(CaseStatus.CLOSED);
        long totalCases = safeguardingCaseService.countAllCases();

        Map<String, Long> summary = new LinkedHashMap<>();
        summary.put("totalReports", submitted + underReviewReports + accepted + referred + closedReports);
        summary.put("pendingReports", submitted + underReviewReports + openCases + underReviewCases);
        summary.put("inProgressReports", investigationCases + pendingDecisionCases);
        summary.put("resolvedReports", resolvedCases + closedCases + closedReports);
        summary.put("totalCases", totalCases);
        summary.put("openCases", openCases);
        summary.put("investigationCases", investigationCases);
        summary.put("resolvedCases", resolvedCases + closedCases);
        return ResponseEntity.ok(summary);
    }
}
