package edu.university.uemssrs.service;

import edu.university.uemssrs.dto.mapper.ReportMapper;
import edu.university.uemssrs.dto.request.SubmitReportRequest;
import edu.university.uemssrs.dto.response.ReportResponse;
import edu.university.uemssrs.entity.CaseCategory;
import edu.university.uemssrs.entity.Report;
import edu.university.uemssrs.entity.ReportStatus;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.exception.ResourceNotFoundException;
import edu.university.uemssrs.repository.CaseCategoryRepository;
import edu.university.uemssrs.repository.ReportRepository;
import edu.university.uemssrs.repository.UserRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ReportService {

    private final ReportRepository reportRepository;
    private final UserRepository userRepository;
    private final CaseCategoryRepository caseCategoryRepository;
    private final ReportMapper reportMapper;

    public ReportService(
            ReportRepository reportRepository,
            UserRepository userRepository,
            CaseCategoryRepository caseCategoryRepository,
            ReportMapper reportMapper) {

        this.reportRepository = reportRepository;
        this.userRepository = userRepository;
        this.caseCategoryRepository = caseCategoryRepository;
        this.reportMapper = reportMapper;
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

        if (request == null) {
            throw new IllegalArgumentException("Report submission request is required.");
        }

        UUID reporterId = request.isAnonymous() ? null : authenticatedUserId;
        Report saved = submitReport(
                request.getTitle(),
                request.getDescription(),
                request.isAnonymous(),
                reporterId,
                request.getCategoryId()
        );
        return reportMapper.toResponse(saved);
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

        return reportMapper.toResponse(report);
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
}