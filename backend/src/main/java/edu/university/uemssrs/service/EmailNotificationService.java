package edu.university.uemssrs.service;

import edu.university.uemssrs.entity.EmailNotificationLog;
import edu.university.uemssrs.entity.SystemSetting;
import edu.university.uemssrs.repository.EmailNotificationLogRepository;
import edu.university.uemssrs.repository.EmailVerificationCodeRepository;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Properties;
import java.time.OffsetDateTime;

/**
 * Dispatches report submission confirmations, live report/case status updates,
 * officer follow-up alerts, and email verification codes to reporters via email,
 * while recording an audit log of each dispatch.
 */
@Service
@Transactional
public class EmailNotificationService {

    private static final Logger logger = LoggerFactory.getLogger(EmailNotificationService.class);

    private final JavaMailSender mailSender;
    private final EmailNotificationLogRepository logRepository;
    private final EmailVerificationCodeRepository verificationCodeRepository;
    private final SystemSettingService settingService;

    @Value("${spring.mail.host:}")
    private String mailHost;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${uemssrs.mail.from:safeguarding@bdu.edu.et}")
    private String defaultFromAddress;

    @Value("${uemssrs.frontend.url:http://localhost:5173}")
    private String frontendUrl;

    public EmailNotificationService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            EmailNotificationLogRepository logRepository,
            EmailVerificationCodeRepository verificationCodeRepository,
            SystemSettingService settingService) {
        this.mailSender = mailSenderProvider.getIfAvailable();
        this.logRepository = logRepository;
        this.verificationCodeRepository = verificationCodeRepository;
        this.settingService = settingService;
    }

    public boolean isSmtpConfigured() {
        SystemSetting settings = settingService.getOrCreateSettings();
        return hasDatabaseSmtp(settings) || hasEnvironmentSmtp();
    }

    public EmailNotificationLog sendReportSubmittedEmail(
            String recipientEmail,
            String reporterName,
            String caseReference,
            String trackingSecret,
            String reportTitle,
            String categoryName,
            String statusLabel) {
        return sendReportSubmittedEmail(
                recipientEmail,
                reporterName,
                caseReference,
                trackingSecret,
                reportTitle,
                categoryName,
                statusLabel,
                null
        );
    }

    @Async
    public void sendReportSubmittedEmailAsync(String recipientEmail, String reporterName,
            String caseReference, String trackingSecret, String reportTitle, String categoryName,
            String statusLabel, String accessToken) {
        sendReportSubmittedEmail(recipientEmail, reporterName, caseReference, trackingSecret,
                reportTitle, categoryName, statusLabel, accessToken);
    }

    public EmailNotificationLog sendReportSubmittedEmail(
            String recipientEmail,
            String reporterName,
            String caseReference,
            String trackingSecret,
            String reportTitle,
            String categoryName,
            String statusLabel,
            String accessToken) {

        if (!isValidEmail(recipientEmail)) {
            return null;
        }

        SystemSetting settings = settingService.getOrCreateSettings();
        if (!settings.isEmailNotifications()) {
            return recordLog(
                    caseReference,
                    recipientEmail,
                    "BDU UEMSSRS Report Confirmation - " + caseReference,
                    "Email notifications are disabled in system settings.",
                    statusLabel,
                    "SKIPPED_DISABLED",
                    null
            );
        }

        String normalizedEmail = recipientEmail.trim();
        String greetingName = "Bahir Dar University Community Member";
        String trackUrl = buildTrackUrl(caseReference, null);

        String subject = String.format(
                "[Bahir Dar University UEMSSRS] Confidential Report Received (%s)",
                caseReference
        );

        String plainSummary = String.format(
                "Your confidential report has been received by Bahir Dar University UEMSSRS. "
                        + "Reference: %s | Status: %s | Tracking: %s",
                caseReference,
                formatStatus(statusLabel),
                trackUrl
        );

        String htmlBody = buildHtmlEmail(
                "Report Received & Confirmation",
                greetingName,
                caseReference,
                "Confidential Report",
                formatStatus(statusLabel),
                String.format(
                        "<p>Your confidential report has been received by the <strong>Bahir Dar University Ethics, Misconduct and Safeguarding Reporting System (UEMSSRS)</strong>.</p>"
                                + "<p>Updates will be sent when your report progresses. Use the reference number and the email verification process to view approved status information.</p>"
                                + "<div style=\"background:#F4F7FC;border:1px solid #D5E1F0;border-radius:8px;padding:14px 16px;margin:16px 0;\">"
                                + "<p style=\"margin:4px 0;\"><strong>Case Reference:</strong> %s</p>"
                                + "<p style=\"margin:4px 0;\"><strong>Current Status:</strong> %s</p>"
                                + "</div>"
                                + "<p style=\"font-size:13px;color:#475569;\">Open the confidential tracking page to enter your reference and request a verification code. No report description or evidence is included in this email.</p>",
                        escape(caseReference),
                        escape(formatStatus(statusLabel))
                ),
                trackUrl,
                "View Submitted Report (" + caseReference + ")"
        );

        return dispatchEmail(
                normalizedEmail,
                caseReference,
                subject,
                plainSummary,
                htmlBody,
                statusLabel,
                settings
        );
    }

    public EmailNotificationLog sendStatusUpdatedEmail(
            String recipientEmail,
            String reporterName,
            String caseReference,
            String reportTitle,
            String previousStatus,
            String newStatus,
            String updateMessage) {
        return sendStatusUpdatedEmail(
                recipientEmail,
                reporterName,
                caseReference,
                reportTitle,
                previousStatus,
                newStatus,
                updateMessage,
                null
        );
    }

    @Async
    public void sendStatusUpdatedEmailAsync(String recipientEmail, String reporterName,
            String caseReference, String reportTitle, String previousStatus, String newStatus,
            String updateMessage, String accessToken) {
        sendStatusUpdatedEmail(recipientEmail, reporterName, caseReference, reportTitle,
                previousStatus, newStatus, updateMessage, accessToken);
    }

    public EmailNotificationLog sendStatusUpdatedEmail(
            String recipientEmail,
            String reporterName,
            String caseReference,
            String reportTitle,
            String previousStatus,
            String newStatus,
            String updateMessage,
            String accessToken) {

        if (!isValidEmail(recipientEmail)) {
            return null;
        }

        if (!verificationCodeRepository.existsByCaseReferenceIgnoreCaseAndEmailIgnoreCaseAndVerifiedTrue(
                caseReference, recipientEmail.trim())) {
            return recordLog(caseReference, recipientEmail.trim(),
                    "BDU UEMSSRS Status Update - " + caseReference,
                    "Status notification skipped because the contact email has not been verified.",
                    newStatus, "SKIPPED_UNVERIFIED", null);
        }

        SystemSetting settings = settingService.getOrCreateSettings();
        if (!settings.isEmailNotifications() || !settings.isCaseUpdateNotifications()) {
            return recordLog(
                    caseReference,
                    recipientEmail,
                    "BDU UEMSSRS Status Update - " + caseReference,
                    "Case update email notifications are disabled in system settings.",
                    newStatus,
                    "SKIPPED_DISABLED",
                    null
            );
        }

        String normalizedEmail = recipientEmail.trim();
        String greetingName = "Bahir Dar University Community Member";
        String trackUrl = buildTrackUrl(caseReference, null);
        String formattedNewStatus = formatStatus(newStatus);
        String formattedPrevStatus = previousStatus != null ? formatStatus(previousStatus) : null;

        String subject = String.format(
                "[Bahir Dar University UEMSSRS] Status Update for %s: %s",
                caseReference,
                formattedNewStatus
        );

        String messageDetail = publicStatusDescription(newStatus);
        String updateTimestamp = OffsetDateTime.now().toString();

        String plainSummary = String.format(
                "The status of your confidential report (%s) has been updated%s to: %s. %s Updated at: %s. Tracking: %s",
                caseReference,
                formattedPrevStatus != null ? " from " + formattedPrevStatus : "",
                formattedNewStatus,
                messageDetail,
                updateTimestamp,
                trackUrl
        );

        String transitionHtml = formattedPrevStatus != null
                ? String.format("<p style=\"margin:4px 0;\"><strong>Previous Status:</strong> %s</p>", escape(formattedPrevStatus))
                : "";

        String htmlBody = buildHtmlEmail(
                "Report Status Updated",
                greetingName,
                caseReference,
                "Confidential Report",
                formattedNewStatus,
                String.format(
                        "<p>The status of your submitted report with <strong>Bahir Dar University UEMSSRS</strong> has been updated.</p>"
                                + "<div style=\"background:#F4F7FC;border:1px solid #D5E1F0;border-radius:8px;padding:14px 16px;margin:16px 0;\">"
                                + "<p style=\"margin:4px 0;\"><strong>Case Reference:</strong> %s</p>"
                                + "%s"
                                + "<p style=\"margin:4px 0;\"><strong>Current Status:</strong> <span style=\"color:#0B3B6E;font-weight:700;\">%s</span></p>"
                                + "<p style=\"margin:4px 0;\"><strong>Updated:</strong> %s</p>"
                                + "<p style=\"margin:8px 0 0;\">%s</p>"
                                + "</div>",
                        escape(caseReference),
                        transitionHtml,
                        escape(formattedNewStatus),
                        escape(updateTimestamp),
                        escape(messageDetail)
                ),
                trackUrl,
                "View Report Status (" + caseReference + ")"
        );

        return dispatchEmail(
                normalizedEmail,
                caseReference,
                subject,
                plainSummary,
                htmlBody,
                newStatus,
                settings
        );
    }

    public EmailNotificationLog sendOfficerMessageEmail(
            String recipientEmail,
            String reporterName,
            String caseReference,
            String reportTitle,
            String currentStatus,
            String messageText,
            String accessToken) {

        if (!isValidEmail(recipientEmail)) {
            return null;
        }

        SystemSetting settings = settingService.getOrCreateSettings();
        if (!settings.isEmailNotifications() || !settings.isCaseUpdateNotifications()) {
            return recordLog(
                    caseReference,
                    recipientEmail,
                    "BDU UEMSSRS Officer Message - " + caseReference,
                    "Case update email notifications are disabled in system settings.",
                    "OFFICER_MESSAGE",
                    "SKIPPED_DISABLED",
                    null
            );
        }

        String normalizedEmail = recipientEmail.trim();
        String greetingName = "Bahir Dar University Community Member";
        String trackUrl = buildTrackUrl(caseReference, null);
        String formattedStatus = formatStatus(currentStatus);

        String subject = String.format(
                "[Bahir Dar University UEMSSRS] New Officer Message on %s",
                caseReference
        );

        String cleanMessage = (messageText == null || messageText.isBlank())
                ? "An authorized safeguarding officer posted a new message on your case."
                : messageText.trim();

        String plainSummary = String.format(
                "Hello %s, an authorized safeguarding officer sent a message regarding your report '%s' (%s): %s. View & Reply: %s",
                greetingName,
                "Confidential Report",
                caseReference,
                cleanMessage,
                trackUrl
        );

        String htmlBody = buildHtmlEmail(
                "New Message From Safeguarding Office",
                greetingName,
                caseReference,
                "Confidential Report",
                formattedStatus,
                String.format(
                        "<p>An authorized safeguarding officer has sent a new update regarding your report:</p>"
                                + "<div style=\"background:#F4F7FC;border:1px solid #D5E1F0;border-left:4px solid #165B9E;border-radius:8px;padding:14px 16px;margin:16px 0;\">"
                                + "<p style=\"margin:0;white-space:pre-line;\">%s</p>"
                                + "</div>"
                                + "<p style=\"font-size:13px;color:#475569;\">Tap the button below to view your report and reply directly if needed.</p>",
                        escape(cleanMessage)
                ),
                trackUrl,
                "View Report & Reply (" + caseReference + ")"
        );

        return dispatchEmail(
                normalizedEmail,
                caseReference,
                subject,
                plainSummary,
                htmlBody,
                "OFFICER_MESSAGE",
                settings
        );
    }

    public EmailNotificationLog sendEmailVerificationCode(
            String recipientEmail,
            String caseReference,
            String verificationCode,
            int expiryMinutes) {

        if (!isValidEmail(recipientEmail)) {
            return null;
        }

        SystemSetting settings = settingService.getOrCreateSettings();
        String normalizedEmail = recipientEmail.trim();
        String trackUrl = buildTrackUrl(caseReference, null);

        String subject = "[Bahir Dar University UEMSSRS] Confidential Report Verification Code";
        String plainSummary = String.format(
                "A verification code was sent for confidential report reference %s. The code expires in %d minutes. The code is not retained in notification logs.",
                caseReference,
                expiryMinutes
        );

        String htmlBody = buildHtmlEmail(
                "Email Verification Code",
                "Bahir Dar University Community Member",
                "Confidential Report",
                "Confidential Tracking",
                "Verification Required",
                String.format(
                        "<p>Use this one-time code to verify access to report reference <strong>%s</strong>:</p>"
                                + "<div style=\"background:#F4F7FC;border:2px dashed #165B9E;border-radius:10px;padding:18px;margin:18px 0;text-align:center;\">"
                                + "<div style=\"font-size:30px;font-weight:800;letter-spacing:6px;color:#0B2D52;\">%s</div>"
                                + "<div style=\"font-size:12px;color:#64748B;margin-top:6px;\">This code expires in %d minutes.</div>"
                                + "</div>"
                                + "<p style=\"font-size:13px;color:#475569;\">If you did not request access to your submitted reports, you can safely ignore this message.</p>",
                        escape(caseReference),
                        escape(verificationCode),
                        expiryMinutes
                ),
                trackUrl,
                "Open Confidential Tracking"
        );

        return dispatchEmail(
                normalizedEmail,
                caseReference,
                subject,
                plainSummary,
                htmlBody,
                "VERIFICATION_CODE",
                settings
        );
    }

    @Async
    public void sendEmailVerificationCodeAsync(String recipientEmail, String caseReference,
            String verificationCode, int expiryMinutes) {
        sendEmailVerificationCode(recipientEmail, caseReference, verificationCode, expiryMinutes);
    }

    public EmailNotificationLog sendTestEmail(String recipientEmail) {
        if (!isValidEmail(recipientEmail)) {
            throw new IllegalArgumentException("Please enter a valid recipient email address.");
        }
        SystemSetting settings = settingService.getOrCreateSettings();
        String normalizedEmail = recipientEmail.trim();
        String emailPortalUrl = buildEmailPortalUrl(normalizedEmail);

        String subject = "[Bahir Dar University UEMSSRS] Test Notification Email";
        String plainSummary = "This is a test notification email from Bahir Dar University UEMSSRS confirming that reporter status emails can reach your phone inbox.";

        String htmlBody = buildHtmlEmail(
                "SMTP Email Delivery Verified",
                "UEMSSRS Administrator",
                "TEST-EMAIL",
                "Email Delivery Verification",
                "Active",
                "<p>Congratulations! Your <strong>Bahir Dar University UEMSSRS</strong> SMTP email server is properly configured and can now deliver automatic report status updates directly to reporters' phones and email inboxes.</p>",
                emailPortalUrl,
                "Open UEMSSRS Track Case"
        );

        return dispatchEmail(
                normalizedEmail,
                "TEST-EMAIL",
                subject,
                plainSummary,
                htmlBody,
                "TEST",
                settings
        );
    }

    @Transactional(readOnly = true)
    public List<EmailNotificationLog> getLogsForCase(String caseReference) {
        if (caseReference == null || caseReference.isBlank()) {
            return List.of();
        }
        return logRepository.findByCaseReferenceIgnoreCaseOrderBySentAtDesc(caseReference.trim());
    }

    private EmailNotificationLog dispatchEmail(
            String recipientEmail,
            String caseReference,
            String subject,
            String plainSummary,
            String htmlBody,
            String statusLabel,
            SystemSetting settings) {

        JavaMailSender activeSender = resolveActiveMailSender(settings);
        if (activeSender == null) {
            logger.info("[BDU-UEMSSRS EMAIL LOGGED - SMTP NOT CONFIGURED] To: {} | Subject: {} | Summary: {}",
                    recipientEmail, subject, plainSummary);
            return recordLog(
                    caseReference,
                    recipientEmail,
                    subject,
                    plainSummary,
                    statusLabel,
                    "LOGGED_NO_SMTP",
                    null
            );
        }

        try {
            MimeMessage mimeMessage = activeSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    mimeMessage,
                    true,
                    StandardCharsets.UTF_8.name()
            );

            String from = resolveFromAddress(settings);
            helper.setFrom(from);
            helper.setTo(recipientEmail);
            helper.setSubject(subject);
            helper.setText(plainSummary, htmlBody);

            activeSender.send(mimeMessage);
            logger.info("Sent BDU UEMSSRS status email to {} for case {}", recipientEmail, caseReference);
            return recordLog(
                    caseReference,
                    recipientEmail,
                    subject,
                    plainSummary,
                    statusLabel,
                    "SENT",
                    null
            );
        } catch (Exception ex) {
            logger.warn("Failed to send SMTP email to {} for case {}: {}", recipientEmail, caseReference, ex.getMessage());
            return recordLog(
                    caseReference,
                    recipientEmail,
                    subject,
                    plainSummary,
                    statusLabel,
                    "FAILED",
                    ex.getMessage()
            );
        }
    }

    private JavaMailSender resolveActiveMailSender(SystemSetting settings) {
        if (hasDatabaseSmtp(settings)) {
            JavaMailSenderImpl impl = new JavaMailSenderImpl();
            impl.setHost(settings.getSmtpHost().trim());
            int port = 587;
            try {
                if (settings.getSmtpPort() != null && !settings.getSmtpPort().isBlank()) {
                    port = Integer.parseInt(settings.getSmtpPort().trim());
                }
            } catch (NumberFormatException ignored) {
                port = 587;
            }
            impl.setPort(port);
            impl.setUsername(settings.getSmtpUsername().trim());
            impl.setPassword(settings.getSmtpPassword());
            impl.setDefaultEncoding(StandardCharsets.UTF_8.name());

            Properties props = impl.getJavaMailProperties();
            props.put("mail.transport.protocol", "smtp");
            props.put("mail.smtp.auth", "true");
            if (port == 465) {
                props.put("mail.smtp.ssl.enable", "true");
                props.put("mail.smtp.starttls.enable", "false");
            } else {
                props.put("mail.smtp.starttls.enable", "true");
            }
            props.put("mail.smtp.connectiontimeout", "8000");
            props.put("mail.smtp.timeout", "8000");
            props.put("mail.smtp.writetimeout", "8000");
            return impl;
        }

        if (hasEnvironmentSmtp()) {
            return mailSender;
        }

        return null;
    }

    private boolean hasDatabaseSmtp(SystemSetting settings) {
        return settings != null
                && settings.isSmtpEnabled()
                && settings.getSmtpHost() != null && !settings.getSmtpHost().isBlank()
                && settings.getSmtpUsername() != null && !settings.getSmtpUsername().isBlank()
                && settings.getSmtpPassword() != null && !settings.getSmtpPassword().isBlank();
    }

    private boolean hasEnvironmentSmtp() {
        return mailSender != null
                && mailHost != null && !mailHost.isBlank()
                && mailUsername != null && !mailUsername.isBlank();
    }

    private String resolveFromAddress(SystemSetting settings) {
        if (hasDatabaseSmtp(settings)) {
            if (settings.getContactEmail() != null && isValidEmail(settings.getContactEmail())
                    && !settings.getSmtpHost().toLowerCase().contains("gmail")) {
                return settings.getContactEmail().trim();
            }
            return settings.getSmtpUsername().trim();
        }
        if (defaultFromAddress != null && !defaultFromAddress.isBlank()) {
            return defaultFromAddress;
        }
        if (settings != null && settings.getContactEmail() != null && !settings.getContactEmail().isBlank()) {
            return settings.getContactEmail();
        }
        return mailUsername;
    }

    private EmailNotificationLog recordLog(
            String caseReference,
            String recipientEmail,
            String subject,
            String bodyPreview,
            String statusLabel,
            String deliveryStatus,
            String errorMessage) {

        EmailNotificationLog log = new EmailNotificationLog();
        log.setCaseReference(caseReference);
        log.setRecipientEmail(recipientEmail);
        log.setSubject(truncate(subject, 250));
        String safePreview = "VERIFICATION_CODE".equals(statusLabel)
                ? "One-time verification code email sent; code content is not retained in logs."
                : bodyPreview;
        log.setBodyPreview(truncate(safePreview, 4000));
        log.setReportStatus(truncate(statusLabel, 60));
        log.setDeliveryStatus(deliveryStatus);
        log.setErrorMessage(truncate(errorMessage, 1000));
        return logRepository.save(log);
    }

    private String buildHtmlEmail(
            String heading,
            String greetingName,
            String caseReference,
            String reportTitle,
            String statusLabel,
            String bodyContent,
            String trackUrl,
            String buttonLabel) {

        return """
                <div style="font-family:'Segoe UI',Arial,sans-serif;background:#F4F7FC;padding:24px;color:#0F2744;">
                  <div style="max-width:600px;margin:0 auto;background:#FFFFFF;border-radius:12px;overflow:hidden;border:1px solid #D5E1F0;">
                    <div style="background:linear-gradient(135deg,#0B2D52 0%%,#165B9E 100%%);color:#FFFFFF;padding:22px 24px;border-bottom:4px solid #F5A623;">
                      <div style="font-size:12px;letter-spacing:1.2px;text-transform:uppercase;color:#FCD37D;font-weight:700;">Bahir Dar University</div>
                      <h1 style="margin:6px 0 0;font-size:20px;font-weight:700;">%s</h1>
                      <div style="font-size:13px;color:#DCE8F7;margin-top:4px;">University Ethics, Misconduct and Safeguarding Reporting System (UEMSSRS)</div>
                    </div>
                    <div style="padding:24px;line-height:1.6;font-size:14px;">
                      <p style="margin-top:0;">Dear <strong>%s</strong>,</p>
                      <p style="margin:4px 0 14px;color:#475569;"><strong>Report Title:</strong> %s &nbsp;|&nbsp; <strong>Status:</strong> %s</p>
                      %s
                      <div style="margin-top:22px;text-align:center;">
                        <a href="%s" style="display:inline-block;background:#0B3B6E;color:#FFFFFF;text-decoration:none;font-weight:700;padding:12px 24px;border-radius:8px;border-bottom:3px solid #F5A623;">%s</a>
                      </div>
                    </div>
                    <div style="background:#F8FAFC;padding:14px 24px;font-size:12px;color:#64748B;border-top:1px solid #E2E8F0;text-align:center;">
                      Bahir Dar University — Wisdom at the Source of the Blue Nile<br/>
                      This is an automated confidential safeguarding status message.
                    </div>
                  </div>
                </div>
                """.formatted(
                escape(heading),
                escape(greetingName),
                escape(reportTitle != null ? reportTitle : "Safeguarding Report"),
                escape(statusLabel),
                bodyContent,
                escape(trackUrl),
                escape(buttonLabel)
        );
    }

    private String buildTrackUrl(String caseReference, String accessToken) {
        String base = resolveFrontendBase();
        String refEncoded = URLEncoder.encode(caseReference != null ? caseReference : "", StandardCharsets.UTF_8);
        if (accessToken != null && !accessToken.isBlank()) {
            String tokenEncoded = URLEncoder.encode(accessToken.trim(), StandardCharsets.UTF_8);
            return base + "/track-case?ref=" + refEncoded + "&token=" + tokenEncoded;
        }
        return base + "/track-case?mode=email&ref=" + refEncoded;
    }

    private String buildEmailPortalUrl(String email) {
        return resolveFrontendBase() + "/track-case?mode=email";
    }

    private String publicStatusDescription(String status) {
        return switch (status == null ? "" : status.trim().toUpperCase()) {
            case "SUBMITTED", "OPEN" -> "Your confidential report has been received by the university.";
            case "UNDER_REVIEW", "PENDING_REVIEW" -> "Your report is undergoing an initial review by the responsible team.";
            case "ACCEPTED", "INVESTIGATION", "UNDER_INVESTIGATION", "PENDING_DECISION" -> "Your report has been accepted for further processing.";
            case "REFERRED" -> "Your report has been forwarded to the appropriate authority for further handling.";
            case "RESOLVED", "CLOSED" -> "The processing of your report has been completed.";
            default -> "Your confidential report has progressed to a new stage.";
        };
    }

    private String resolveFrontendBase() {
        return (frontendUrl == null || frontendUrl.isBlank())
                ? "http://localhost:5173"
                : frontendUrl.replaceAll("/+$", "");
    }

    private boolean isValidEmail(String email) {
        return email != null && !email.isBlank() && email.contains("@");
    }

    public static String formatStatus(String status) {
        if (status == null || status.isBlank()) {
            return "Submitted";
        }
        return switch (status.trim().toUpperCase()) {
            case "SUBMITTED" -> "Submitted";
            case "OPEN" -> "Open (Received)";
            case "UNDER_REVIEW", "PENDING_REVIEW" -> "Under Review";
            case "ACCEPTED" -> "Accepted for Case Review";
            case "INVESTIGATION", "UNDER_INVESTIGATION" -> "Under Investigation";
            case "PENDING_DECISION" -> "Pending Formal Decision";
            case "REFERRED" -> "Referred";
            case "RESOLVED" -> "Resolved";
            case "CLOSED" -> "Closed";
            default -> status.replace('_', ' ');
        };
    }

    private String escape(String value) {
        return HtmlUtils.htmlEscape(value == null ? "" : value);
    }

    private String truncate(String value, int maxLen) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLen ? value : value.substring(0, maxLen);
    }
}
