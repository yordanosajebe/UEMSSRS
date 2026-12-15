package edu.university.uemssrs.service;

import edu.university.uemssrs.dto.mapper.ReportMapper;
import edu.university.uemssrs.dto.request.SubmitReportRequest;
import edu.university.uemssrs.dto.request.UpdateReportRequest;
import edu.university.uemssrs.dto.response.ReportResponse;
import edu.university.uemssrs.dto.response.ReportTrackingResponse;
import edu.university.uemssrs.entity.CaseCategory;
import edu.university.uemssrs.entity.CaseReport;
import edu.university.uemssrs.entity.Decision;
import edu.university.uemssrs.entity.NotificationType;
import edu.university.uemssrs.entity.Report;
import edu.university.uemssrs.entity.ReportFollowUpMessage;
import edu.university.uemssrs.entity.ReportStatus;
import edu.university.uemssrs.entity.RoleName;
import edu.university.uemssrs.entity.SafeguardingCase;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.entity.UserRole;
import edu.university.uemssrs.exception.ResourceNotFoundException;
import edu.university.uemssrs.repository.CaseCategoryRepository;
import edu.university.uemssrs.repository.CaseReportRepository;
import edu.university.uemssrs.repository.DecisionRepository;
import edu.university.uemssrs.repository.ReportFollowUpMessageRepository;
import edu.university.uemssrs.repository.ReportRepository;
import edu.university.uemssrs.repository.UserRepository;
import edu.university.uemssrs.repository.UserRoleRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.EnumSet;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ReportService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final ReportRepository reportRepository;
    private final UserRepository userRepository;
    private final CaseCategoryRepository caseCategoryRepository;
    private final ReportMapper reportMapper;
    private final AuditEventService auditEventService;
    private final NotificationService notificationService;
    private final CaseReportRepository caseReportRepository;
    private final DecisionRepository decisionRepository;
    private ReportFollowUpMessageRepository followUpMessageRepository;
    private UserRoleRepository userRoleRepository;

    @Autowired(required = false)
    public void setFollowUpMessageRepository(ReportFollowUpMessageRepository followUpMessageRepository) {
        this.followUpMessageRepository = followUpMessageRepository;
    }

    @Autowired(required = false)
    public void setUserRoleRepository(UserRoleRepository userRoleRepository) {
        this.userRoleRepository = userRoleRepository;
    }

    public ReportService(
            ReportRepository reportRepository,
            UserRepository userRepository,
            CaseCategoryRepository caseCategoryRepository,
            ReportMapper reportMapper) {
        this(
                reportRepository,
                userRepository,
                caseCategoryRepository,
                reportMapper,
                null,
                null,
                null,
                null
        );
    }

    @Autowired
    public ReportService(
            ReportRepository reportRepository,
            UserRepository userRepository,
            CaseCategoryRepository caseCategoryRepository,
            ReportMapper reportMapper,
            AuditEventService auditEventService,
            NotificationService notificationService,
            CaseReportRepository caseReportRepository,
            DecisionRepository decisionRepository) {

        this.reportRepository = reportRepository;
        this.userRepository = userRepository;
        this.caseCategoryRepository = caseCategoryRepository;
        this.reportMapper = reportMapper;
        this.auditEventService = auditEventService;
        this.notificationService = notificationService;
        this.caseReportRepository = caseReportRepository;
        this.decisionRepository = decisionRepository;
    }

    // Submit a new report
    public Report submitReport(
            String title,
            String description,
            boolean anonymous,
            UUID reporterId,
            UUID categoryId) {

        validateTitle(title);
        validateDescription(description);
        validateId(categoryId, "Category ID");

        CaseCategory category = getRequiredCategory(categoryId);

        if (!category.isActive()) {
            throw new IllegalStateException(
                    "Reports cannot be submitted under an inactive category."
            );
        }

        User reporter = null;

        if (!anonymous) {
            validateId(reporterId, "Reporter ID");
            reporter = getRequiredUser(reporterId);
        }

        Report report = new Report();

        report.setReportReference(generateReportReference());
        report.setTitle(title.trim());
        report.setDescription(description.trim());
        report.setAnonymous(anonymous);
        report.setCategory(category);
        report.setReporter(reporter);
        report.setStatus(ReportStatus.SUBMITTED);

        return reportRepository.save(report);
    }

    // Find report by ID
    @Transactional(readOnly = true)
    public Report findById(UUID reportId) {

        validateId(reportId, "Report ID");

        return getRequiredReport(reportId);
    }

    // Get all reports with pagination, newest first
    @Transactional(readOnly = true)
    public Page<Report> getAllReports(Pageable pageable) {

        validatePageable(pageable);

        return reportRepository
                .findAllByOrderBySubmittedAtDesc(pageable);
    }

    // Get reports by status
    @Transactional(readOnly = true)
    public Page<Report> getReportsByStatus(
            ReportStatus status,
            Pageable pageable) {

        validateStatus(status);
        validatePageable(pageable);

        return reportRepository
                .findByStatusOrderBySubmittedAtDesc(status, pageable);
    }

    // Get reports belonging to a category
    @Transactional(readOnly = true)
    public Page<Report> getReportsByCategory(
            UUID categoryId,
            Pageable pageable) {

        validateId(categoryId, "Category ID");
        validatePageable(pageable);

        return reportRepository
                .findByCategory_IdOrderBySubmittedAtDesc(
                        categoryId, pageable
                );
    }

    // Get reports submitted by a particular user
    @Transactional(readOnly = true)
    public Page<Report> getReportsByReporter(
            UUID reporterId,
            Pageable pageable) {

        validateId(reporterId, "Reporter ID");
        validatePageable(pageable);

        return reportRepository
                .findByReporter_IdOrderBySubmittedAtDesc(
                        reporterId, pageable
                );
    }

    // Get anonymous reports
    @Transactional(readOnly = true)
    public Page<Report> getAnonymousReports(Pageable pageable) {

        validatePageable(pageable);

        return reportRepository
                .findByAnonymousTrueOrderBySubmittedAtDesc(pageable);
    }

    // Get reports by category and status
    @Transactional(readOnly = true)
    public Page<Report> getReportsByCategoryAndStatus(
            UUID categoryId,
            ReportStatus status,
            Pageable pageable) {

        validateId(categoryId, "Category ID");
        validateStatus(status);
        validatePageable(pageable);

        return reportRepository
                .findByCategory_IdAndStatusOrderBySubmittedAtDesc(
                        categoryId, status, pageable
                );
    }

    // Search reports by title or description
    @Transactional(readOnly = true)
    public Page<Report> searchReports(
            String keyword,
            Pageable pageable) {

        if (keyword == null || keyword.isBlank()) {
            throw new IllegalArgumentException(
                    "Search keyword cannot be empty."
            );
        }

        validatePageable(pageable);

        String searchTerm = keyword.trim();

        return reportRepository
                .findByTitleContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
                        searchTerm,
                        searchTerm,
                        pageable
                );
    }

    // Update report status
    public Report updateReportStatus(
            UUID reportId,
            ReportStatus newStatus) {

        validateId(reportId, "Report ID");
        validateStatus(newStatus);

        Report report = getRequiredReport(reportId);

        report.setStatus(newStatus);

        return reportRepository.save(report);
    }

    // Update report content
    public Report updateReport(
            UUID reportId,
            String title,
            String description,
            UUID categoryId) {

        validateId(reportId, "Report ID");
        validateId(categoryId, "Category ID");
        validateTitle(title);
        validateDescription(description);

        Report report = getRequiredReport(reportId);
        CaseCategory category = getRequiredCategory(categoryId);

        if (!category.isActive()) {
            throw new IllegalStateException(
                    "Cannot assign a report to an inactive category."
            );
        }

        report.setTitle(title.trim());
        report.setDescription(description.trim());
        report.setCategory(category);

        return reportRepository.save(report);
    }

    // Check whether a report exists
    @Transactional(readOnly = true)
    public boolean reportExists(UUID reportId) {

        validateId(reportId, "Report ID");

        return reportRepository.existsById(reportId);
    }

    // Check whether a report belongs to a particular reporter
    @Transactional(readOnly = true)
    public boolean reportBelongsToReporter(
            UUID reportId,
            UUID reporterId) {

        validateId(reportId, "Report ID");
        validateId(reporterId, "Reporter ID");

        return reportRepository
                .existsByIdAndReporter_Id(reportId, reporterId);
    }

    // Submit a new report from a validated request DTO
    public ReportResponse submitReport(
            SubmitReportRequest request,
            UUID authenticatedUserId) {
        String clientIp = null;
        if (request != null && !request.isAnonymous()
                && RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            clientIp = edu.university.uemssrs.security.ClientIpResolver.resolve(attrs.getRequest());
        }
        return submitReport(request, authenticatedUserId, clientIp);
    }

    /**
     * Submits an authenticated report (either anonymous or confidential identified),
     * generating a report reference, optional one-time tracking code, notification, and audit trail.
     */
    public ReportResponse submitReport(
            SubmitReportRequest request,
            UUID authenticatedUserId,
            String clientIp) {
        return submitReportInternal(request, authenticatedUserId, clientIp, false);
    }

    /**
     * Submits a public report (either anonymous or confidential identified with public contact details),
     * always generating a report reference and one-time tracking code.
     */
    public ReportResponse submitPublicReport(SubmitReportRequest request, String clientIp) {
        if (request == null) {
            throw new IllegalArgumentException("Report submission request is required.");
        }
        return submitReportInternal(request, null, request.isAnonymous() ? null : clientIp, true);
    }

    private ReportResponse submitReportInternal(
            SubmitReportRequest request,
            UUID authenticatedUserId,
            String clientIp,
            boolean generateTrackingForIdentifiedPublic) {

        if (request == null) {
            throw new IllegalArgumentException("Report submission request is required.");
        }

        boolean anonymous = request.isAnonymous();
        UUID reporterId = anonymous ? null : authenticatedUserId;
        boolean issueTrackingCode = anonymous || generateTrackingForIdentifiedPublic;
        String rawTrackingCode = issueTrackingCode ? generateTrackingCode() : null;

        validateTitle(request.getTitle());
        validateDescription(request.getDescription());
        validateId(request.getCategoryId(), "Category ID");

        CaseCategory category = getRequiredCategory(request.getCategoryId());
        if (!category.isActive()) {
            throw new IllegalStateException("Reports cannot be submitted under an inactive category.");
        }

        User reporter = null;
        if (!anonymous && reporterId != null) {
            reporter = getRequiredUser(reporterId);
        }

        Report report = new Report();
        report.setReportReference(generateReportReference());
        report.setTitle(request.getTitle().trim());
        report.setDescription(request.getDescription().trim());
        report.setAnonymous(anonymous);
        report.setCategory(category);
        report.setReporter(reporter);
        report.setStatus(ReportStatus.SUBMITTED);
        report.setPriority(normalizePriority(request.getPriority()));
        if (request.getIncidentDate() != null && !request.getIncidentDate().isBlank()) {
            report.setIncidentDate(request.getIncidentDate().trim());
        }
        if (request.getLocation() != null && !request.getLocation().isBlank()) {
            report.setLocation(request.getLocation().trim());
        }
        if (!anonymous && request.getReporter() != null) {
            SubmitReportRequest.ReporterContact contact = request.getReporter();
            if (contact.getName() != null && !contact.getName().isBlank()) {
                report.setContactName(contact.getName().trim());
            }
            if (contact.getEmail() != null && !contact.getEmail().isBlank()) {
                report.setContactEmail(contact.getEmail().trim());
            }
            if (contact.getPhone() != null && !contact.getPhone().isBlank()) {
                report.setContactPhone(contact.getPhone().trim());
            }
            if (contact.getRole() != null && !contact.getRole().isBlank()) {
                report.setContactAffiliation(contact.getRole().trim());
            }
        }
        if (rawTrackingCode != null) {
            report.setTrackingTokenHash(hashTrackingCode(rawTrackingCode));
        }

        Report saved = reportRepository.save(report);

        if (auditEventService != null) {
            if (anonymous) {
                auditEventService.recordAnonymousEvent(
                        "ANONYMOUS_REPORT_SUBMITTED",
                        "Report",
                        saved.getId() != null ? saved.getId().toString() : saved.getReportReference(),
                        "Anonymous report submitted under category: " + category.getName()
                );
            } else {
                auditEventService.recordEvent(
                        reporter,
                        "REPORT_SUBMITTED",
                        "Report",
                        saved.getId() != null ? saved.getId().toString() : saved.getReportReference(),
                        "Confidential identified report submitted under category: " + category.getName(),
                        clientIp
                );
            }
        }

        if (!anonymous && notificationService != null && reporter != null) {
            notificationService.createNotification(
                    reporter.getId(),
                    "Report Received (" + saved.getReportReference() + ")",
                    "Your confidential report \"" + saved.getTitle() + "\" has been received for safeguarding intake review.",
                    NotificationType.REPORT_RECEIVED
            );
        }

        notifyIntakeAndAdminStaffOfNewReport(saved, category.getName());

        ReportResponse response = reportMapper.toResponse(saved);
        if (rawTrackingCode != null) {
            response.setTrackingCode(rawTrackingCode);
        }
        return response;
    }

    private void notifyIntakeAndAdminStaffOfNewReport(Report saved, String categoryName) {
        if (notificationService == null || userRoleRepository == null || saved == null) {
            return;
        }
        java.util.Set<UUID> recipientIds = new java.util.LinkedHashSet<>();
        for (RoleName roleName : List.of(RoleName.SYSTEM_ADMINISTRATOR, RoleName.INTAKE_OFFICER)) {
            for (UserRole ur : userRoleRepository.findByRole_NameAndActiveTrue(roleName)) {
                if (ur.getUser() != null && ur.getUser().isEnabled() && ur.getUser().getId() != null) {
                    recipientIds.add(ur.getUser().getId());
                }
            }
        }
        String modeLabel = saved.isAnonymous() ? "Anonymous" : "Confidential";
        String title = "New " + modeLabel + " Report (" + saved.getReportReference() + ")";
        String message = "A new " + modeLabel.toLowerCase() + " report (" + saved.getReportReference()
                + ") under " + categoryName + " is awaiting intake review.";
        for (UUID staffId : recipientIds) {
            notificationService.createNotification(staffId, title, message, NotificationType.REPORT_RECEIVED);
        }
    }

    /**
     * Submits a completely unauthenticated anonymous report without recording user identity or IP.
     */
    public ReportResponse submitAnonymousReport(SubmitReportRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Report submission request is required.");
        }
        request.setAnonymous(true);
        return submitReport(request, null, null);
    }

    /**
     * Privacy-safe status lookup for reports using reportReference and trackingCode.
     */
    @Transactional(readOnly = true)
    public ReportTrackingResponse trackAnonymousReport(String reportReference, String trackingCode) {
        Report report = verifyAnonymousReportAccess(reportReference, trackingCode);
        return buildTrackingResponse(report);
    }

    /**
     * Records a confidential follow-up message from a report holder authenticated via trackingCode.
     */
    public ReportTrackingResponse addTrackingFollowUpMessage(
            String reportReference,
            String trackingCode,
            String messageText) {
        if (messageText == null || messageText.isBlank()) {
            throw new IllegalArgumentException("Follow-up message cannot be empty.");
        }
        Report report = verifyAnonymousReportAccess(reportReference, trackingCode);

        if (followUpMessageRepository != null) {
            ReportFollowUpMessage msg = new ReportFollowUpMessage();
            msg.setReport(report);
            msg.setSenderLabel("Reporter (You)");
            msg.setFromOfficer(false);
            msg.setMessage(messageText.trim());
            followUpMessageRepository.save(msg);
        }

        if (auditEventService != null) {
            auditEventService.recordAnonymousEvent(
                    "REPORTER_FOLLOW_UP_SENT",
                    "Report",
                    report.getId() != null ? report.getId().toString() : report.getReportReference(),
                    "Follow-up note added via tracking channel for " + report.getReportReference()
            );
        }

        return buildTrackingResponse(report);
    }

    @Transactional(readOnly = true)
    public List<ReportTrackingResponse.TrackingMessageSummary> getFollowUpMessages(UUID reportId) {
        if (followUpMessageRepository == null || reportId == null) {
            return List.of();
        }
        return followUpMessageRepository.findByReport_IdOrderByCreatedAtAsc(reportId).stream()
                .map(m -> new ReportTrackingResponse.TrackingMessageSummary(
                        m.getId(),
                        m.getSenderLabel(),
                        m.getCreatedAt(),
                        m.getMessage()
                ))
                .toList();
    }

    public ReportTrackingResponse.TrackingMessageSummary addOfficerFollowUpReply(
            UUID reportId,
            UUID officerId,
            String messageText) {
        validateId(reportId, "Report ID");
        if (messageText == null || messageText.isBlank()) {
            throw new IllegalArgumentException("Reply message cannot be empty.");
        }
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Report not found: " + reportId));

        if (followUpMessageRepository == null) {
            throw new IllegalStateException("Follow-up messaging repository is unavailable.");
        }

        ReportFollowUpMessage msg = new ReportFollowUpMessage();
        msg.setReport(report);
        msg.setSenderLabel("Safeguarding Office");
        msg.setFromOfficer(true);
        msg.setMessage(messageText.trim());
        ReportFollowUpMessage saved = followUpMessageRepository.save(msg);

        if (auditEventService != null && officerId != null) {
            User officer = userRepository.findById(officerId).orElse(null);
            auditEventService.recordEvent(
                    officer,
                    "OFFICER_FOLLOW_UP_REPLY",
                    "Report",
                    report.getId().toString(),
                    "Safeguarding office posted tracking-channel update on " + report.getReportReference(),
                    null
            );
        }

        return new ReportTrackingResponse.TrackingMessageSummary(
                saved.getId(),
                saved.getSenderLabel(),
                saved.getCreatedAt(),
                saved.getMessage()
        );
    }

    /**
     * Verifies a report's tracking code using constant-time SHA-256 comparison.
     */
    @Transactional(readOnly = true)
    public Report verifyAnonymousReportAccess(String reportReference, String trackingCode) {
        if (reportReference == null || reportReference.isBlank()) {
            throw new IllegalArgumentException("Report reference is required.");
        }
        if (trackingCode == null || trackingCode.isBlank()) {
            throw new IllegalArgumentException("Tracking code is required.");
        }

        Report report = reportRepository.findByReportReference(reportReference.trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Report not found for reference: " + reportReference));

        if (report.getTrackingTokenHash() == null) {
            throw new AccessDeniedException("Tracking is not enabled for this report.");
        }

        String candidateHash = hashTrackingCode(trackingCode.trim());
        byte[] expectedBytes = report.getTrackingTokenHash().getBytes(StandardCharsets.UTF_8);
        byte[] candidateBytes = candidateHash.getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expectedBytes, candidateBytes)) {
            throw new AccessDeniedException("Invalid report reference or tracking code.");
        }

        return report;
    }

    private ReportTrackingResponse buildTrackingResponse(Report report) {
        List<ReportTrackingResponse.LinkedCaseSummary> linkedCases = buildLinkedCaseSummaries(report.getId());
        ReportTrackingResponse tracking = new ReportTrackingResponse();
        tracking.setReportReference(report.getReportReference());
        tracking.setTitle(report.getTitle());
        tracking.setCategoryName(report.getCategory() != null ? report.getCategory().getName() : null);
        tracking.setAnonymous(report.isAnonymous());
        tracking.setStatus(report.getStatus());
        tracking.setSubmittedAt(report.getSubmittedAt());
        tracking.setLinkedCases(linkedCases);
        tracking.setMessages(getFollowUpMessages(report.getId()));

        java.time.OffsetDateTime latest = linkedCases.stream()
                .map(ReportTrackingResponse.LinkedCaseSummary::updatedAt)
                .filter(java.util.Objects::nonNull)
                .max(java.time.OffsetDateTime::compareTo)
                .orElse(report.getSubmittedAt());
        tracking.setLastUpdated(latest);

        if (!linkedCases.isEmpty()) {
            ReportTrackingResponse.LinkedCaseSummary primaryCase = linkedCases.getFirst();
            tracking.setPublicMessage("Your report has been linked to safeguarding case "
                    + primaryCase.caseReference() + " (status: " + primaryCase.caseStatus() + ").");
        } else {
            tracking.setPublicMessage(switch (report.getStatus()) {
                case SUBMITTED -> "Your report has been securely received and is awaiting initial triage.";
                case UNDER_REVIEW -> "Your report is currently under initial safeguarding review.";
                case ACCEPTED -> "Your report has been accepted for safeguarding case handling.";
                case REFERRED -> "Your report has been referred to the appropriate university authority.";
                case CLOSED -> "This report has been reviewed and closed.";
            });
        }
        return tracking;
    }

    private String normalizePriority(String raw) {
        if (raw == null || raw.isBlank()) {
            return "Medium";
        }
        String trimmed = raw.trim();
        if ("Low".equalsIgnoreCase(trimmed)) return "Low";
        if ("High".equalsIgnoreCase(trimmed)) return "High";
        return "Medium";
    }

    /**
     * Retrieves all reports for authorized safeguarding officers (omitting reporter identity on anonymous reports).
     */
    @Transactional(readOnly = true)
    public Page<ReportResponse> getAllReportResponsesForOfficer(Pageable pageable) {
        return getAllReports(pageable).map(reportMapper::toOfficerResponse);
    }

    @Transactional(readOnly = true)
    public Page<ReportResponse> getReportResponsesByStatusForOfficer(ReportStatus status, Pageable pageable) {
        return getReportsByStatus(status, pageable).map(reportMapper::toOfficerResponse);
    }

    @Transactional(readOnly = true)
    public Page<ReportResponse> getReportResponsesByCategoryForOfficer(UUID categoryId, Pageable pageable) {
        return getReportsByCategory(categoryId, pageable).map(reportMapper::toOfficerResponse);
    }

    @Transactional(readOnly = true)
    public Page<ReportResponse> getAnonymousReportResponsesForOfficer(Pageable pageable) {
        return getAnonymousReports(pageable).map(reportMapper::toOfficerResponse);
    }

    @Transactional(readOnly = true)
    public Page<ReportResponse> searchReportResponsesForOfficer(String keyword, Pageable pageable) {
        return searchReports(keyword, pageable).map(reportMapper::toOfficerResponse);
    }

    @Transactional(readOnly = true)
    public ReportResponse getReportResponseByReferenceForUser(
            String reportReference,
            UUID userId,
            boolean isStaff) {
        if (reportReference == null || reportReference.isBlank()) {
            throw new IllegalArgumentException("Report reference is required.");
        }
        Report report = reportRepository.findByReportReference(reportReference.trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Report not found: " + reportReference));

        boolean isOwner = report.getReporter() != null && userId.equals(report.getReporter().getId());
        if (!isStaff && !isOwner) {
            throw new AccessDeniedException("You do not have permission to view this report.");
        }

        return isStaff ? reportMapper.toOfficerResponse(report) : reportMapper.toResponse(report);
    }

    /**
     * Allows a report owner (while SUBMITTED) or an authorized officer to update report details.
     */
    public ReportResponse updateReportForUser(
            UUID reportId,
            UpdateReportRequest request,
            UUID actorId,
            boolean isOfficer,
            String clientIp) {
        validateId(reportId, "Report ID");
        validateId(actorId, "User ID");
        if (request == null) {
            throw new IllegalArgumentException("Update report request is required.");
        }

        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Report not found: " + reportId));

        boolean isOwner = report.getReporter() != null && actorId.equals(report.getReporter().getId());
        if (!isOfficer && !isOwner) {
            throw new AccessDeniedException("You do not have permission to update this report.");
        }
        if (!isOfficer && report.getStatus() != ReportStatus.SUBMITTED) {
            throw new IllegalArgumentException("Reports can only be edited by the submitter while status is SUBMITTED.");
        }

        Report updated = updateReport(
                reportId,
                request.getTitle(),
                request.getDescription(),
                request.getCategoryId()
        );

        User actor = getRequiredUser(actorId);
        if (auditEventService != null) {
            auditEventService.recordEvent(
                    actor,
                    "REPORT_UPDATED",
                    "Report",
                    updated.getId().toString(),
                    "Updated report " + updated.getReportReference(),
                    clientIp
            );
        }

        return isOfficer ? reportMapper.toOfficerResponse(updated) : reportMapper.toResponse(updated);
    }

    /**
     * Updates a report's intake status, logs an audit event, and notifies an identified reporter.
     */
    public ReportResponse updateReportStatusForOfficer(
            UUID reportId,
            ReportStatus newStatus,
            String changeReason,
            UUID officerId,
            String clientIp) {
        validateId(reportId, "Report ID");
        validateStatus(newStatus);
        validateId(officerId, "Officer ID");

        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Report not found: " + reportId));

        ReportStatus previousStatus = report.getStatus();
        report.setStatus(newStatus);
        Report saved = reportRepository.save(report);

        User officer = getRequiredUser(officerId);
        if (auditEventService != null) {
            String reasonDetail = (changeReason == null || changeReason.isBlank()) ? "" : " Reason: " + changeReason.trim();
            auditEventService.recordEvent(
                    officer,
                    "REPORT_STATUS_UPDATED",
                    "Report",
                    saved.getId().toString(),
                    "Report " + saved.getReportReference() + " status changed from " + previousStatus + " to " + newStatus + "." + reasonDetail,
                    clientIp
            );
        }

        if (!saved.isAnonymous() && saved.getReporter() != null && notificationService != null) {
            notificationService.createNotification(
                    saved.getReporter().getId(),
                    "Report Status Updated (" + saved.getReportReference() + ")",
                    "Your report status changed from " + previousStatus + " to " + newStatus + ".",
                    NotificationType.STATUS_UPDATED
            );
        }

        return reportMapper.toOfficerResponse(saved);
    }

    // Get paginated report DTOs for a reporter inside a read-only transaction
    @Transactional(readOnly = true)
    public Page<ReportResponse> getReportResponsesByReporter(
            UUID reporterId,
            Pageable pageable) {

        return getReportsByReporter(reporterId, pageable)
                .map(reportMapper::toResponse);
    }

    // Get recent report DTOs for the dashboard
    @Transactional(readOnly = true)
    public List<ReportResponse> getRecentReportResponsesByReporter(
            UUID reporterId,
            int limit) {

        validateId(reporterId, "Reporter ID");
        int safeLimit = Math.max(limit, 1);

        Pageable pageable = PageRequest.of(
                0,
                safeLimit,
                Sort.by(Sort.Direction.DESC, "submittedAt")
        );

        return reportRepository
                .findByReporter_IdOrderBySubmittedAtDesc(reporterId, pageable)
                .map(reportMapper::toResponse)
                .getContent();
    }

    // Retrieve a single report DTO if owned by the user or accessed by staff
    @Transactional(readOnly = true)
    public ReportResponse getReportResponseForUser(
            UUID reportId,
            UUID userId,
            boolean isStaff) {

        validateId(reportId, "Report ID");
        validateId(userId, "User ID");

        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Report not found: " + reportId
                ));

        boolean isOwner = report.getReporter() != null
                && userId.equals(report.getReporter().getId());

        if (!isStaff && !isOwner) {
            throw new AccessDeniedException(
                    "You do not have permission to view this report."
            );
        }

        return isStaff ? reportMapper.toOfficerResponse(report) : reportMapper.toResponse(report);
    }

    @Transactional(readOnly = true)
    public long countReportsByReporter(UUID reporterId) {
        validateId(reporterId, "Reporter ID");
        return reportRepository.countByReporter_Id(reporterId);
    }

    @Transactional(readOnly = true)
    public long countPendingReportsByReporter(UUID reporterId) {
        validateId(reporterId, "Reporter ID");
        return reportRepository.countByReporter_IdAndStatus(
                reporterId,
                ReportStatus.SUBMITTED
        );
    }

    @Transactional(readOnly = true)
    public long countInProgressReportsByReporter(UUID reporterId) {
        validateId(reporterId, "Reporter ID");
        return reportRepository.countByReporter_IdAndStatusIn(
                reporterId,
                EnumSet.of(
                        ReportStatus.UNDER_REVIEW,
                        ReportStatus.ACCEPTED,
                        ReportStatus.REFERRED
                )
        );
    }

    @Transactional(readOnly = true)
    public long countResolvedReportsByReporter(UUID reporterId) {
        validateId(reporterId, "Reporter ID");
        return reportRepository.countByReporter_IdAndStatus(
                reporterId,
                ReportStatus.CLOSED
        );
    }

    // Count reports by status
    @Transactional(readOnly = true)
    public long countReportsByStatus(ReportStatus status) {

        validateStatus(status);

        return reportRepository.countByStatus(status);
    }

    // Count anonymous reports
    @Transactional(readOnly = true)
    public long countAnonymousReports() {

        return reportRepository.countByAnonymousTrue();
    }

    // Required report lookup
    private Report getRequiredReport(UUID reportId) {

        return reportRepository.findById(reportId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Report not found: " + reportId
                ));
    }

    // Required user lookup
    private User getRequiredUser(UUID userId) {

        return userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "User not found: " + userId
                ));
    }

    // Required category lookup
    private CaseCategory getRequiredCategory(UUID categoryId) {

        return caseCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Category not found: " + categoryId
                ));
    }

    // Validate UUID
    private void validateId(UUID id, String fieldName) {

        if (id == null) {
            throw new IllegalArgumentException(
                    fieldName + " cannot be null."
            );
        }
    }

    // Validate report title
    private void validateTitle(String title) {

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "Report title is required."
            );
        }

        if (title.trim().length() > 200) {
            throw new IllegalArgumentException(
                    "Report title cannot exceed 200 characters."
            );
        }
    }

    // Validate report description
    private void validateDescription(String description) {

        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException(
                    "Report description is required."
            );
        }

        if (description.trim().length() > 5000) {
            throw new IllegalArgumentException(
                    "Report description cannot exceed 5000 characters."
            );
        }
    }

    // Validate report status
    private void validateStatus(ReportStatus status) {

        if (status == null) {
            throw new IllegalArgumentException(
                    "Report status cannot be null."
            );
        }
    }

    // Validate pagination
    private void validatePageable(Pageable pageable) {

        if (pageable == null) {
            throw new IllegalArgumentException(
                    "Pagination information cannot be null."
            );
        }
    }

    private List<ReportTrackingResponse.LinkedCaseSummary> buildLinkedCaseSummaries(UUID reportId) {
        if (caseReportRepository == null || reportId == null) {
            return List.of();
        }
        return caseReportRepository.findByReport_Id(reportId).stream()
                .map(CaseReport::getSafeguardingCase)
                .map(sc -> {
                    List<ReportTrackingResponse.DecisionSummary> decisions = decisionRepository == null
                            ? List.of()
                            : decisionRepository.findBySafeguardingCase_IdOrderByDecidedAtDesc(sc.getId())
                                    .stream()
                                    .map(d -> new ReportTrackingResponse.DecisionSummary(
                                            d.getDecisionType(),
                                            d.getDecisionReference(),
                                            d.getDecidedAt()
                                    ))
                                    .toList();
                    return new ReportTrackingResponse.LinkedCaseSummary(
                            sc.getCaseReference(),
                            sc.getStatus(),
                            sc.getUpdatedAt(),
                            decisions
                    );
                })
                .toList();
    }

    private String generateReportReference() {
        for (int attempt = 0; attempt < 5; attempt++) {
            String candidate = "BDU-RPT-" + UUID.randomUUID().toString()
                    .replace("-", "")
                    .substring(0, 10)
                    .toUpperCase();
            if (!reportRepository.existsByReportReference(candidate)) {
                return candidate;
            }
        }
        return "BDU-RPT-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }

    private String generateTrackingCode() {
        byte[] bytes = new byte[12];
        SECURE_RANDOM.nextBytes(bytes);
        return "TRK-" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashTrackingCode(String rawCode) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawCode.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable.", e);
        }
    }
}