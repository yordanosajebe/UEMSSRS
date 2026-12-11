package edu.university.uemssrs.controller.web;

import edu.university.uemssrs.dto.response.ReportResponse;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.security.CurrentUserService;
import edu.university.uemssrs.service.ReportService;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;
import java.util.UUID;

/**
 * Renders the authenticated user's dashboard with live report statistics and recent activity.
 */
@Controller
public class DashboardPageController {

    private static final int RECENT_REPORTS_LIMIT = 5;

    private final ReportService reportService;
    private final CurrentUserService currentUserService;

    public DashboardPageController(
            ReportService reportService,
            CurrentUserService currentUserService) {

        this.reportService = reportService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication, Model model) {
        User currentUser = currentUserService.getRequiredUser(authentication);
        UUID userId = currentUser.getId();

        long totalReports = reportService.countReportsByReporter(userId);
        long pendingReports = reportService.countPendingReportsByReporter(userId);
        long inProgressReports = reportService.countInProgressReportsByReporter(userId);
        long resolvedReports = reportService.countResolvedReportsByReporter(userId);
        List<ReportResponse> recentReports =
                reportService.getRecentReportResponsesByReporter(userId, RECENT_REPORTS_LIMIT);

        model.addAttribute("activeNav", "dashboard");
        model.addAttribute("pageTitle", "Dashboard");
        model.addAttribute("pageSubtitle", "UEMSSRS PORTAL");
        model.addAttribute("totalReports", totalReports);
        model.addAttribute("pendingReports", pendingReports);
        model.addAttribute("inProgressReports", inProgressReports);
        model.addAttribute("resolvedReports", resolvedReports);
        model.addAttribute("recentReports", recentReports);

        return "portal/dashboard";
    }
}
