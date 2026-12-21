package edu.university.uemssrs.service;

import edu.university.uemssrs.entity.CaseReport;
import edu.university.uemssrs.entity.CaseStatus;
import edu.university.uemssrs.entity.Report;
import edu.university.uemssrs.entity.ReportStatus;
import edu.university.uemssrs.entity.SafeguardingCase;
import edu.university.uemssrs.repository.CaseReportRepository;
import edu.university.uemssrs.repository.ReportRepository;
import edu.university.uemssrs.repository.SafeguardingCaseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;

/**
 * Synchronizes linked Report statuses when a SafeguardingCase updates
 * and dispatches email status and message notifications to the reporter.
 */
@Service
@Transactional
public class CaseStatusSyncService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final CaseReportRepository caseReportRepository;
    private final ReportRepository reportRepository;
    private final SafeguardingCaseRepository caseRepository;
    private final EmailNotificationService emailNotificationService;

    public CaseStatusSyncService(
            CaseReportRepository caseReportRepository,
            ReportRepository reportRepository,
            SafeguardingCaseRepository caseRepository,
            EmailNotificationService emailNotificationService) {
        this.caseReportRepository = caseReportRepository;
        this.reportRepository = reportRepository;
        this.caseRepository = caseRepository;
        this.emailNotificationService = emailNotificationService;
    }

    public void syncAndNotifyStatusChange(
            SafeguardingCase safeguardingCase,
            CaseStatus previousStatus,
            CaseStatus newStatus,
            String updateMessage) {

        if (safeguardingCase == null || newStatus == null) {
            return;
        }

        ReportStatus targetReportStatus = mapCaseToReportStatus(newStatus);
        List<CaseReport> linked = caseReportRepository.findBySafeguardingCase_Id(safeguardingCase.getId());
        ReporterContact contact = resolveContact(safeguardingCase, linked);

        for (CaseReport cr : linked) {
            Report report = cr.getReport();
            if (report != null && report.getStatus() != targetReportStatus) {
                report.setStatus(targetReportStatus);
                reportRepository.save(report);
            }
        }

        if (contact.email() != null && !contact.email().isBlank()) {
            String accessToken = ensureAccessToken(safeguardingCase);
            emailNotificationService.sendStatusUpdatedEmailAsync(
                    contact.email(),
                    contact.name(),
                    safeguardingCase.getCaseReference(),
                    safeguardingCase.getTitle(),
                    previousStatus != null ? previousStatus.name() : null,
                    newStatus.name(),
                    updateMessage,
                    accessToken
            );
        }
    }

    public void notifyReporterOfOfficerMessage(SafeguardingCase safeguardingCase, String messageText) {
        if (safeguardingCase == null || messageText == null || messageText.isBlank()) {
            return;
        }

        List<CaseReport> linked = caseReportRepository.findBySafeguardingCase_Id(safeguardingCase.getId());
        ReporterContact contact = resolveContact(safeguardingCase, linked);
        if (contact.email() != null && !contact.email().isBlank()) {
            String accessToken = ensureAccessToken(safeguardingCase);
            emailNotificationService.sendOfficerMessageEmail(
                    contact.email(),
                    contact.name(),
                    safeguardingCase.getCaseReference(),
                    safeguardingCase.getTitle(),
                    safeguardingCase.getStatus() != null ? safeguardingCase.getStatus().name() : "OPEN",
                    messageText,
                    accessToken
            );
        }
    }

    public String ensureAccessToken(SafeguardingCase safeguardingCase) {
        if (safeguardingCase.getPublicAccessToken() != null && !safeguardingCase.getPublicAccessToken().isBlank()) {
            return safeguardingCase.getPublicAccessToken();
        }
        byte[] bytes = new byte[24];
        SECURE_RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        safeguardingCase.setPublicAccessToken(token);
        caseRepository.save(safeguardingCase);
        return token;
    }

    private ReporterContact resolveContact(SafeguardingCase safeguardingCase, List<CaseReport> linked) {
        String reporterEmail = safeguardingCase.getReporterEmail();
        String reporterName = safeguardingCase.getReporterName();

        for (CaseReport cr : linked) {
            Report report = cr.getReport();
            if (report != null) {
                if ((reporterEmail == null || reporterEmail.isBlank()) && report.getReporterEmail() != null) {
                    reporterEmail = report.getReporterEmail();
                }
                if ((reporterEmail == null || reporterEmail.isBlank()) && report.getReporter() != null) {
                    reporterEmail = report.getReporter().getEmail();
                }
                if ((reporterName == null || reporterName.isBlank()) && report.getReporterName() != null) {
                    reporterName = report.getReporterName();
                }
            }
        }
        return new ReporterContact(reporterEmail, reporterName);
    }

    private ReportStatus mapCaseToReportStatus(CaseStatus caseStatus) {
        return switch (caseStatus) {
            case OPEN -> ReportStatus.SUBMITTED;
            case UNDER_REVIEW -> ReportStatus.UNDER_REVIEW;
            case INVESTIGATION, PENDING_DECISION -> ReportStatus.ACCEPTED;
            case REFERRED -> ReportStatus.REFERRED;
            case RESOLVED, CLOSED -> ReportStatus.CLOSED;
        };
    }

    private record ReporterContact(String email, String name) {
    }
}
