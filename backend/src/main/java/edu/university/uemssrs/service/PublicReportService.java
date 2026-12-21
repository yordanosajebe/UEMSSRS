package edu.university.uemssrs.service;

import edu.university.uemssrs.entity.AuditEvent;
import edu.university.uemssrs.entity.CaseCategory;
import edu.university.uemssrs.entity.CaseReport;
import edu.university.uemssrs.entity.CaseStatus;
import edu.university.uemssrs.entity.CaseStatusHistory;
import edu.university.uemssrs.entity.Communication;
import edu.university.uemssrs.entity.Decision;
import edu.university.uemssrs.entity.EmailNotificationLog;
import edu.university.uemssrs.entity.EmailVerificationCode;
import edu.university.uemssrs.entity.NotificationType;
import edu.university.uemssrs.entity.Report;
import edu.university.uemssrs.entity.ReportStatus;
import edu.university.uemssrs.entity.RoleName;
import edu.university.uemssrs.entity.SafeguardingCase;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.entity.UserRole;
import edu.university.uemssrs.exception.ResourceNotFoundException;
import edu.university.uemssrs.repository.CaseCategoryRepository;
import edu.university.uemssrs.repository.CaseReportRepository;
import edu.university.uemssrs.repository.CaseStatusHistoryRepository;
import edu.university.uemssrs.repository.CommunicationRepository;
import edu.university.uemssrs.repository.DecisionRepository;
import edu.university.uemssrs.repository.EmailVerificationCodeRepository;
import edu.university.uemssrs.repository.ReportRepository;
import edu.university.uemssrs.repository.SafeguardingCaseRepository;
import edu.university.uemssrs.repository.UserRepository;
import edu.university.uemssrs.repository.UserRoleRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.security.SecureRandom;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class PublicReportService {

    private static final String SECRET_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String SYSTEM_USERNAME = "uemssrs.system";
    private static final int OTP_EXPIRY_MINUTES = 10;
    private static final int OTP_RESEND_COOLDOWN_SECONDS = 60;
    private static final int OTP_MAX_REQUESTS_PER_HOUR = 5;
    private static final int EMAIL_SESSION_HOURS = 12;
    private static final int MAX_OTP_ATTEMPTS = 5;

    private final ReportRepository reportRepository;
    private final SafeguardingCaseRepository caseRepository;
    private final CaseCategoryRepository categoryRepository;
    private final CaseReportRepository caseReportRepository;
    private final CaseStatusHistoryRepository statusHistoryRepository;
    private final CommunicationRepository communicationRepository;
    private final DecisionRepository decisionRepository;
    private final EmailVerificationCodeRepository verificationCodeRepository;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final EvidenceService evidenceService;
    private final EvidenceStorageService evidenceStorageService;
    private final SystemSettingService settingService;
    private final EmailNotificationService emailNotificationService;
    private final NotificationService notificationService;
    private final AuditEventService auditEventService;
    private final PasswordEncoder passwordEncoder;

    public PublicReportService(
            ReportRepository reportRepository,
            SafeguardingCaseRepository caseRepository,
            CaseCategoryRepository categoryRepository,
            CaseReportRepository caseReportRepository,
            CaseStatusHistoryRepository statusHistoryRepository,
            CommunicationRepository communicationRepository,
            DecisionRepository decisionRepository,
            EmailVerificationCodeRepository verificationCodeRepository,
            UserRepository userRepository,
            UserRoleRepository userRoleRepository,
            EvidenceService evidenceService,
            EvidenceStorageService evidenceStorageService,
            SystemSettingService settingService,
            EmailNotificationService emailNotificationService,
            NotificationService notificationService,
            AuditEventService auditEventService,
            PasswordEncoder passwordEncoder) {
        this.reportRepository = reportRepository;
        this.caseRepository = caseRepository;
        this.categoryRepository = categoryRepository;
        this.caseReportRepository = caseReportRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.communicationRepository = communicationRepository;
        this.decisionRepository = decisionRepository;
        this.verificationCodeRepository = verificationCodeRepository;
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.evidenceService = evidenceService;
        this.evidenceStorageService = evidenceStorageService;
        this.settingService = settingService;
        this.emailNotificationService = emailNotificationService;
        this.notificationService = notificationService;
        this.auditEventService = auditEventService;
        this.passwordEncoder = passwordEncoder;
    }

    public Map<String, Object> submitPublicReport(
            Map<String, Object> payload,
            MultipartFile[] files,
            User authenticatedUser) {

        if (payload == null) {
            throw new IllegalArgumentException("Report payload is required.");
        }

        String title = stringVal(payload.get("title"));
        String description = stringVal(payload.get("description"));
        if (title.isBlank()) {
            throw new IllegalArgumentException("Report title is required.");
        }
        if (description.length() < 20) {
            throw new IllegalArgumentException("Please provide at least 20 characters describing the incident.");
        }

        boolean anonymous = payload.get("anonymous") == null || Boolean.parseBoolean(String.valueOf(payload.get("anonymous")));
        String priority = normalizePriority(stringVal(payload.get("priority")));
        String location = truncate(stringVal(payload.get("location")), 255);
        LocalDate incidentDate = parseDate(stringVal(payload.get("incidentDate")));
        CaseCategory category = resolveCategory(payload.get("categoryId"), payload.get("category"));

        @SuppressWarnings("unchecked")
        Map<String, Object> reporterMap = payload.get("reporter") instanceof Map<?, ?> m
                ? (Map<String, Object>) m
                : null;

        String reporterName = !anonymous && reporterMap != null ? truncate(stringVal(reporterMap.get("name")), 150) : null;
        String reporterPhone = !anonymous && reporterMap != null ? truncate(stringVal(reporterMap.get("phone")), 50) : null;
        String reporterAffiliation = !anonymous && reporterMap != null ? truncate(stringVal(reporterMap.get("role")), 80) : null;

        String reporterEmail = null;
        if (reporterMap != null && !stringVal(reporterMap.get("email")).isBlank()) {
            reporterEmail = stringVal(reporterMap.get("email")).toLowerCase(Locale.ROOT);
        } else if (!stringVal(payload.get("notificationEmail")).isBlank()) {
            reporterEmail = stringVal(payload.get("notificationEmail")).toLowerCase(Locale.ROOT);
        } else if (!stringVal(payload.get("email")).isBlank()) {
            reporterEmail = stringVal(payload.get("email")).toLowerCase(Locale.ROOT);
        } else if (!anonymous && authenticatedUser != null) {
            reporterEmail = authenticatedUser.getEmail();
            if (reporterName == null || reporterName.isBlank()) {
                reporterName = (authenticatedUser.getFirstName() + " " + authenticatedUser.getLastName()).trim();
            }
        }

        if (!anonymous && (reporterEmail == null || reporterEmail.isBlank())) {
            throw new IllegalArgumentException("An email address is required for confidential identified reports.");
        }
        if (reporterEmail != null && !reporterEmail.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("Please provide a valid email address for status updates.");
        }

        String caseReference = settingService.generateNextCaseReference();
        String trackingSecret = generateTrackingSecret();
        String secretHash = passwordEncoder.encode(trackingSecret);
        String publicAccessToken = (reporterEmail != null && !reporterEmail.isBlank())
                ? generateAccessToken()
                : null;

        Report report = new Report();
        report.setTitle(truncate(title, 200));
        report.setDescription(truncate(description, 5000));
        report.setAnonymous(anonymous);
        report.setStatus(ReportStatus.SUBMITTED);
        report.setCategory(category);
        report.setCaseReference(caseReference);
        report.setPriority(priority);
        report.setLocation(location.isBlank() ? null : location);
        report.setIncidentDate(incidentDate);
        report.setReporterName(reporterName == null || reporterName.isBlank() ? null : reporterName);
        report.setReporterEmail(reporterEmail);
        report.setReporterPhone(reporterPhone == null || reporterPhone.isBlank() ? null : reporterPhone);
        report.setReporterAffiliation(reporterAffiliation == null || reporterAffiliation.isBlank() ? null : reporterAffiliation);
        report.setTrackingSecretHash(secretHash);
        if (!anonymous && authenticatedUser != null) {
            report.setReporter(authenticatedUser);
        }
        Report savedReport = reportRepository.save(report);

        SafeguardingCase safeguardingCase = new SafeguardingCase();
        safeguardingCase.setCaseReference(caseReference);
        safeguardingCase.setTitle(truncate(title, 200));
        safeguardingCase.setSummary(truncate(description, 5000));
        safeguardingCase.setStatus(CaseStatus.OPEN);
        safeguardingCase.setCategoryName(category.getName());
        safeguardingCase.setPriority(priority);
        safeguardingCase.setLocation(location.isBlank() ? null : location);
        safeguardingCase.setIncidentDate(incidentDate);
        safeguardingCase.setAnonymous(anonymous);
        safeguardingCase.setReporterName(report.getReporterName());
        safeguardingCase.setReporterEmail(reporterEmail);
        safeguardingCase.setReporterPhone(report.getReporterPhone());
        safeguardingCase.setReporterAffiliation(report.getReporterAffiliation());
        safeguardingCase.setTrackingSecretHash(secretHash);
        safeguardingCase.setPublicAccessToken(publicAccessToken);
        SafeguardingCase savedCase = caseRepository.save(safeguardingCase);

        User actorUser = resolveActorUser(authenticatedUser);
        CaseReport link = new CaseReport();
        link.setSafeguardingCase(savedCase);
        link.setReport(savedReport);
        link.setLinkedBy(actorUser);
        link.setLinkingReason("Automatically linked on report submission.");
        caseReportRepository.save(link);

        int storedEvidenceCount = 0;
        if (files != null) {
            for (MultipartFile file : files) {
                if (file == null || file.isEmpty()) {
                    continue;
                }
                EvidenceStorageService.StoredFile stored = evidenceStorageService.store(file, caseReference);
                evidenceService.registerEvidence(
                        savedCase.getId(),
                        actorUser.getId(),
                        stored.originalFileName(),
                        stored.contentType(),
                        stored.fileSize(),
                        stored.storageKey(),
                        stored.checksum(),
                        "Uploaded by reporter during initial submission"
                );
                storedEvidenceCount++;
            }
        }

        notifyAdminsOfNewReport(savedCase);
        recordAudit(
                authenticatedUser,
                "PUBLIC_REPORT_SUBMITTED",
                "Report",
                savedReport.getId().toString(),
                "Submitted report " + caseReference + (anonymous ? " (anonymous)" : " (identified)")
        );

        boolean confirmationQueued = reporterEmail != null && !reporterEmail.isBlank();
        if (confirmationQueued) {
            emailNotificationService.sendReportSubmittedEmailAsync(
                    reporterEmail,
                    reporterName,
                    caseReference,
                    trackingSecret,
                    savedReport.getTitle(),
                    category.getName(),
                    savedReport.getStatus().name(),
                    publicAccessToken
            );
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("id", savedReport.getId());
        response.put("caseId", savedCase.getId());
        response.put("caseReference", caseReference);
        response.put("trackingSecret", trackingSecret);
        response.put("title", savedReport.getTitle());
        response.put("categoryName", category.getName());
        response.put("priority", priority);
        response.put("status", savedReport.getStatus().name());
        response.put("caseStatus", savedCase.getStatus().name());
        response.put("anonymous", anonymous);
        response.put("submittedAt", savedReport.getSubmittedAt());
        response.put("evidenceCount", storedEvidenceCount);
        response.put("hasReporterEmail", reporterEmail != null && !reporterEmail.isBlank());
        response.put("recipientEmail", maskEmail(reporterEmail));
        response.put("smtpConfigured", emailNotificationService.isSmtpConfigured());
        response.put("emailSent", false);
        response.put("emailDeliveryStatus", confirmationQueued ? "QUEUED" : "NO_EMAIL_PROVIDED");
        if (confirmationQueued) {
            response.put("emailNotificationNote", "A confidential submission confirmation is being sent. Verify your contact email through report tracking to receive status notifications.");
        }
        return response;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> trackCase(String caseReference, String trackingSecret) {
        return trackCase(caseReference, trackingSecret, null, null);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> trackCase(
            String caseReference,
            String trackingSecret,
            String accessToken,
            String emailSessionToken) {
        SafeguardingCase safeguardingCase = verifyTrackingAccess(
                caseReference,
                trackingSecret,
                accessToken,
                emailSessionToken
        );
        return buildPublicTrackingResponse(safeguardingCase);
    }

    public Map<String, Object> sendFollowUpMessage(String caseReference, String trackingSecret, String message) {
        return sendFollowUpMessage(caseReference, trackingSecret, null, null, message);
    }

    public Map<String, Object> sendFollowUpMessage(
            String caseReference,
            String trackingSecret,
            String accessToken,
            String emailSessionToken,
            String message) {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Follow-up message cannot be empty.");
        }
        SafeguardingCase safeguardingCase = verifyTrackingAccess(
                caseReference,
                trackingSecret,
                accessToken,
                emailSessionToken
        );
        User sender = resolveActorUser(null);

        Communication comm = new Communication();
        comm.setSafeguardingCase(safeguardingCase);
        comm.setSender(sender);
        comm.setMessage("[Reporter Follow-Up] " + message.trim());
        comm.setConfidential(false);
        communicationRepository.save(comm);

        notifyAdminsAndOfficersOfFollowUp(safeguardingCase);
        return buildPublicTrackingResponse(safeguardingCase);
    }

    public Map<String, Object> resendStatusEmail(String caseReference, String trackingSecret) {
        return resendStatusEmail(caseReference, trackingSecret, null, null);
    }

    public Map<String, Object> resendStatusEmail(
            String caseReference,
            String trackingSecret,
            String accessToken,
            String emailSessionToken) {
        SafeguardingCase safeguardingCase = verifyTrackingAccess(
                caseReference,
                trackingSecret,
                accessToken,
                emailSessionToken
        );
        String email = resolveCaseReporterEmail(safeguardingCase);
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("No email address is registered for this report.");
        }

        if (safeguardingCase.getPublicAccessToken() == null || safeguardingCase.getPublicAccessToken().isBlank()) {
            safeguardingCase.setPublicAccessToken(generateAccessToken());
            caseRepository.save(safeguardingCase);
        }

        EmailNotificationLog log = emailNotificationService.sendStatusUpdatedEmail(
                email,
                safeguardingCase.getReporterName(),
                safeguardingCase.getCaseReference(),
                safeguardingCase.getTitle(),
                null,
                safeguardingCase.getStatus().name(),
                buildPublicStatusMessage(safeguardingCase),
                safeguardingCase.getPublicAccessToken()
        );

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("caseReference", safeguardingCase.getCaseReference());
        res.put("recipientEmail", maskEmail(email));
        res.put("deliveryStatus", log != null ? log.getDeliveryStatus() : "SKIPPED");
        res.put("sent", log != null && "SENT".equals(log.getDeliveryStatus()));
        res.put("message", log != null && "SENT".equals(log.getDeliveryStatus())
                ? "Latest report status emailed to " + maskEmail(email) + "."
                : "Status email recorded for " + maskEmail(email) + ".");
        return res;
    }

    public Map<String, Object> requestEmailVerificationCode(String caseReference, String email) {
        String reference = caseReference == null ? "" : caseReference.trim();
        String normalized = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        String genericMessage = "If the reference and email match a report, a verification code will be sent.";
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", genericMessage);
        result.put("expiresInMinutes", OTP_EXPIRY_MINUTES);

        if (reference.isBlank() || normalized.isBlank()
                || !normalized.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) return result;
        SafeguardingCase safeguardingCase = caseRepository.findByCaseReferenceIgnoreCase(reference).orElse(null);
        String caseEmail = safeguardingCase == null ? null : resolveCaseReporterEmail(safeguardingCase);
        if (caseEmail == null || !caseEmail.equalsIgnoreCase(normalized)) return result;

        OffsetDateTime now = OffsetDateTime.now();
        EmailVerificationCode previous = verificationCodeRepository
                .findTopByCaseReferenceIgnoreCaseOrderByCreatedAtDesc(reference).orElse(null);
        if (previous != null && previous.getCreatedAt() != null
                && previous.getCreatedAt().isAfter(now.minusSeconds(OTP_RESEND_COOLDOWN_SECONDS))) return result;
        if (verificationCodeRepository.countByCaseReferenceIgnoreCaseAndCreatedAtAfter(
                safeguardingCase.getCaseReference(), now.minusHours(1)) >= OTP_MAX_REQUESTS_PER_HOUR) return result;

        String code = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
        EmailVerificationCode entry = new EmailVerificationCode();
        entry.setEmail(normalized);
        entry.setCaseReference(safeguardingCase.getCaseReference());
        entry.setCodeHash(passwordEncoder.encode(code));
        entry.setExpiresAt(now.plusMinutes(OTP_EXPIRY_MINUTES));
        verificationCodeRepository.save(entry);
        emailNotificationService.sendEmailVerificationCodeAsync(normalized, safeguardingCase.getCaseReference(), code, OTP_EXPIRY_MINUTES);
        return result;
    }

    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public Map<String, Object> verifyEmailCodeAndListReports(String caseReference, String email, String code) {
        String reference = caseReference == null ? "" : caseReference.trim();
        String normalized = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        EmailVerificationCode entry = verificationCodeRepository
                .findTopByCaseReferenceIgnoreCaseOrderByCreatedAtDesc(reference).orElse(null);
        OffsetDateTime now = OffsetDateTime.now();
        if (entry == null || !entry.getEmail().equalsIgnoreCase(normalized) || entry.isVerified()
                || entry.getExpiresAt().isBefore(now) || entry.getAttempts() >= MAX_OTP_ATTEMPTS
                || code == null || !code.trim().matches("\\d{6}")
                || !passwordEncoder.matches(code.trim(), entry.getCodeHash())) {
            if (entry != null && normalized.equalsIgnoreCase(entry.getEmail()) && !entry.isVerified()
                    && entry.getExpiresAt().isAfter(now) && entry.getAttempts() < MAX_OTP_ATTEMPTS) {
                entry.setAttempts(entry.getAttempts() + 1);
                verificationCodeRepository.save(entry);
            }
            throw new IllegalArgumentException("We could not verify those tracking details. Request a new code and try again.");
        }

        SafeguardingCase safeguardingCase = caseRepository.findByCaseReferenceIgnoreCase(reference).orElse(null);
        if (safeguardingCase == null || !normalized.equalsIgnoreCase(resolveCaseReporterEmail(safeguardingCase))) {
            throw new IllegalArgumentException("We could not verify those tracking details. Request a new code and try again.");
        }
        String sessionToken = generateAccessToken();
        entry.setVerified(true);
        entry.setSessionToken(hashSessionToken(sessionToken));
        entry.setSessionExpiresAt(now.plusHours(EMAIL_SESSION_HOURS));
        verificationCodeRepository.save(entry);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("emailSessionToken", sessionToken);
        result.put("report", buildPublicTrackingResponse(safeguardingCase));
        return result;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> lookupReportsByEmail(String email) {
        throw new IllegalArgumentException("Email lookup is unavailable. Use your report reference and email verification.");
    }

    private SafeguardingCase verifyTrackingAccess(
            String caseReference,
            String trackingSecret,
            String accessToken,
            String emailSessionToken) {
        if (caseReference == null || caseReference.isBlank()) {
            throw new IllegalArgumentException("Case reference is required.");
        }

        SafeguardingCase safeguardingCase = caseRepository
                .findByCaseReferenceIgnoreCase(caseReference.trim())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "We could not verify your tracking information. Please check your case reference and secret."
                ));

        if (accessToken != null && !accessToken.isBlank()) {
            throw new IllegalArgumentException("This tracking link needs email verification. Request a verification code to continue.");
        }

        if (emailSessionToken != null && !emailSessionToken.isBlank()) {
            EmailVerificationCode session = verificationCodeRepository
                    .findBySessionToken(hashSessionToken(emailSessionToken.trim()))
                    .orElse(null);
            if (session != null
                    && session.isVerified()
                    && caseReference.trim().equalsIgnoreCase(session.getCaseReference())
                    && session.getSessionExpiresAt() != null
                    && session.getSessionExpiresAt().isAfter(OffsetDateTime.now())) {
                String caseEmail = resolveCaseReporterEmail(safeguardingCase);
                if (caseEmail != null && caseEmail.equalsIgnoreCase(session.getEmail())) {
                    return safeguardingCase;
                }
            }
            throw new IllegalArgumentException("Your email verification session expired. Please verify your email again.");
        }

        if (trackingSecret == null || trackingSecret.isBlank()) {
            throw new IllegalArgumentException("Both case reference and tracking secret are required.");
        }

        String storedHash = safeguardingCase.getTrackingSecretHash();
        if (storedHash == null || !passwordEncoder.matches(trackingSecret.trim(), storedHash)) {
            throw new IllegalArgumentException(
                    "We could not verify your tracking information. Please check your case reference and secret."
            );
        }
        return safeguardingCase;
    }

    private Map<String, Object> buildPublicTrackingResponse(SafeguardingCase sc) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("caseReference", sc.getCaseReference());
        result.put("status", sc.getStatus().name());
        result.put("submittedAt", sc.getCreatedAt() != null ? sc.getCreatedAt().toLocalDate().toString() : "");
        result.put("lastUpdated", sc.getUpdatedAt() != null ? sc.getUpdatedAt().toLocalDate().toString() : "");
        result.put("publicMessage", buildPublicStatusMessage(sc));
        List<CaseStatusHistory> history = statusHistoryRepository
                .findBySafeguardingCase_IdOrderByChangedAtDesc(sc.getId());
        result.put("progress", buildProgressSteps(sc, history));

        List<Communication> publicComms = communicationRepository
                .findBySafeguardingCase_IdOrderBySentAtDesc(sc.getId(), PageRequest.of(0, 50))
                .getContent()
                .stream()
                .filter(c -> !c.isConfidential())
                .toList();

        List<Map<String, Object>> messages = new ArrayList<>();
        for (int i = publicComms.size() - 1; i >= 0; i--) {
            Communication c = publicComms.get(i);
            String rawText = c.getMessage() == null ? "" : c.getMessage();
            boolean fromReporter = rawText.startsWith("[Reporter Follow-Up]");
            String cleanText = fromReporter
                    ? rawText.replaceFirst("^\\[Reporter Follow-Up]\\s*", "")
                    : rawText;
            Map<String, Object> msg = new LinkedHashMap<>();
            msg.put("id", c.getId());
            msg.put("sender", fromReporter ? "Reporter (You)" : "BDU Safeguarding Office");
            msg.put("date", c.getSentAt() != null ? c.getSentAt().toLocalDate().toString() : "");
            msg.put("text", cleanText);
            messages.add(msg);
        }
        result.put("messages", messages);

        return result;
    }

    private String resolveCaseReporterEmail(SafeguardingCase sc) {
        if (sc.getReporterEmail() != null && !sc.getReporterEmail().isBlank()) {
            return sc.getReporterEmail();
        }
        return caseReportRepository.findBySafeguardingCase_Id(sc.getId()).stream()
                .map(CaseReport::getReport)
                .map(r -> r.getReporterEmail() != null ? r.getReporterEmail()
                        : (r.getReporter() != null ? r.getReporter().getEmail() : null))
                .filter(e -> e != null && !e.isBlank())
                .findFirst()
                .orElse(null);
    }

    private String buildPublicStatusMessage(SafeguardingCase sc) {
        return switch (sc.getStatus()) {
            case OPEN -> "Your report has been received and queued for initial safeguarding screening.";
            case UNDER_REVIEW -> "Your report is currently under initial safeguarding review by an authorized officer.";
            case INVESTIGATION -> "An authorized safeguarding/investigation officer is actively investigating your report.";
            case PENDING_DECISION -> "The investigation phase is complete and the case is pending formal decision.";
            case REFERRED -> "Your report has been forwarded to the appropriate authority for further handling.";
            case RESOLVED -> "A formal resolution decision has been recorded for this case.";
            case CLOSED -> "This case has been formally closed.";
        };
    }

    private List<Map<String, Object>> buildProgressSteps(SafeguardingCase safeguardingCase, List<CaseStatusHistory> history) {
        List<CaseStatusHistory> chronological = new ArrayList<>(history);
        java.util.Collections.reverse(chronological);
        List<Map<String, Object>> steps = new ArrayList<>();
        steps.add(step("SUBMITTED", "Your confidential report has been received by the university.",
                safeguardingCase.getCreatedAt(), true));
        for (CaseStatusHistory item : chronological) {
            CaseStatus stage = item.getNewStatus();
            String label = publicStatusLabel(stage);
            steps.add(step(label, publicStatusDescription(stage), item.getChangedAt(), true));
        }
        steps.get(steps.size() - 1).put("active", true);
        return steps;
    }

    private String publicStatusLabel(CaseStatus status) {
        return switch (status) {
            case OPEN -> "SUBMITTED";
            case UNDER_REVIEW -> "UNDER_REVIEW";
            case INVESTIGATION, PENDING_DECISION -> "ACCEPTED";
            case REFERRED -> "REFERRED";
            case RESOLVED, CLOSED -> "CLOSED";
        };
    }

    private String publicStatusDescription(CaseStatus status) {
        return switch (status) {
            case OPEN -> "Your confidential report has been received by the university.";
            case UNDER_REVIEW -> "Your report is undergoing an initial review by the responsible team.";
            case INVESTIGATION, PENDING_DECISION -> "Your report has been accepted for further processing.";
            case REFERRED -> "Your report has been forwarded to the appropriate authority for further handling.";
            case RESOLVED, CLOSED -> "The processing of your report has been completed.";
        };
    }

    private Map<String, Object> step(String title, String description, OffsetDateTime changedAt, boolean completed) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("title", title);
        map.put("description", description);
        map.put("completed", completed);
        map.put("active", false);
        map.put("changedAt", changedAt);
        return map;
    }

    private CaseCategory resolveCategory(Object categoryIdObj, Object categoryNameObj) {
        if (categoryIdObj != null && !String.valueOf(categoryIdObj).isBlank()) {
            String rawId = String.valueOf(categoryIdObj).trim();
            try {
                UUID uuid = UUID.fromString(rawId);
                return categoryRepository.findById(uuid)
                        .orElseThrow(() -> new IllegalArgumentException("Selected category was not found."));
            } catch (IllegalArgumentException ignored) {
                Optional<CaseCategory> byName = categoryRepository.findByNameIgnoreCase(rawId);
                if (byName.isPresent()) {
                    return byName.get();
                }
            }
        }
        if (categoryNameObj != null && !String.valueOf(categoryNameObj).isBlank()) {
            Optional<CaseCategory> byName = categoryRepository.findByNameIgnoreCase(String.valueOf(categoryNameObj).trim());
            if (byName.isPresent()) {
                return byName.get();
            }
        }
        return categoryRepository.findByActiveTrueOrderByNameAsc().stream()
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Please select a valid report category."));
    }

    private User resolveActorUser(User preferred) {
        if (preferred != null) {
            return preferred;
        }
        return userRepository.findByUsername(SYSTEM_USERNAME)
                .orElseGet(() -> userRepository.findAll().stream().findFirst()
                        .orElseThrow(() -> new IllegalStateException("System account is not initialized.")));
    }

    private void notifyAdminsOfNewReport(SafeguardingCase sc) {
        List<UserRole> adminRoles = new ArrayList<>();
        adminRoles.addAll(userRoleRepository.findByRole_NameAndActiveTrue(RoleName.SYSTEM_ADMINISTRATOR));
        adminRoles.addAll(userRoleRepository.findByRole_NameAndActiveTrue(RoleName.INTAKE_OFFICER));
        adminRoles.stream()
                .map(UserRole::getUser)
                .filter(User::isEnabled)
                .map(User::getId)
                .distinct()
                .forEach(userId -> notificationService.createNotification(
                        userId,
                        "New Report Submitted (" + sc.getCaseReference() + ")",
                        sc.getCaseReference() + " — " + sc.getTitle() + " (" + sc.getPriority() + " priority)",
                        NotificationType.REPORT_RECEIVED
                ));
    }

    private void notifyAdminsAndOfficersOfFollowUp(SafeguardingCase sc) {
        userRoleRepository.findByRole_NameAndActiveTrue(RoleName.SYSTEM_ADMINISTRATOR).stream()
                .map(UserRole::getUser)
                .filter(User::isEnabled)
                .map(User::getId)
                .distinct()
                .forEach(userId -> notificationService.createNotification(
                        userId,
                        "Reporter Follow-Up (" + sc.getCaseReference() + ")",
                        "A new follow-up message was received on case " + sc.getCaseReference() + ".",
                        NotificationType.INFORMATION_REQUESTED
                ));
    }

    private void recordAudit(User user, String action, String entityType, String entityId, String details) {
        AuditEvent event = new AuditEvent();
        event.setUser(user);
        event.setAction(action);
        event.setEntityType(entityType);
        event.setEntityId(entityId);
        event.setDetails(truncate(details, 2000));
        auditEventService.save(event);
    }

    private String generateTrackingSecret() {
        StringBuilder sb = new StringBuilder("BDU-");
        for (int i = 0; i < 8; i++) {
            if (i == 4) {
                sb.append('-');
            }
            sb.append(SECRET_ALPHABET.charAt(SECURE_RANDOM.nextInt(SECRET_ALPHABET.length())));
        }
        return sb.toString();
    }

    private String generateAccessToken() {
        byte[] bytes = new byte[24];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashSessionToken(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable.", ex);
        }
    }

    private boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null || a.length() != b.length()) {
            return false;
        }
        int result = 0;
        for (int i = 0; i < a.length(); i++) {
            result |= a.charAt(i) ^ b.charAt(i);
        }
        return result == 0;
    }

    private String normalizeValidEmail(String email) {
        if (email == null || email.isBlank() || !email.trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("Please enter a valid email address.");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizePriority(String value) {
        if (value == null || value.isBlank()) {
            return "Medium";
        }
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "high" -> "High";
            case "low" -> "Low";
            default -> "Medium";
        };
    }

    private LocalDate parseDate(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    private String stringVal(Object obj) {
        return obj == null ? "" : String.valueOf(obj).trim();
    }

    private String truncate(String val, int maxLen) {
        if (val == null) {
            return "";
        }
        return val.length() <= maxLen ? val : val.substring(0, maxLen);
    }

    private String maskEmail(String email) {
        if (email == null || !email.contains("@")) {
            return null;
        }
        String[] parts = email.split("@", 2);
        String local = parts[0];
        if (local.length() <= 2) {
            return local.charAt(0) + "***@" + parts[1];
        }
        return local.substring(0, 2) + "***@" + parts[1];
    }
}
