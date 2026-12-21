package edu.university.uemssrs.dto.response;

/**
 * Aggregated report counts shown on the authenticated user's dashboard.
 */
public record DashboardSummaryResponse(
        long totalReports,
        long pendingReports,
        long inProgressReports,
        long resolvedReports,
        long unreadNotifications
) {
}
