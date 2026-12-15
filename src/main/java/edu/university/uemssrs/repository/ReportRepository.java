package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.Report;
import edu.university.uemssrs.entity.ReportStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReportRepository extends JpaRepository<Report, UUID> {

    // Retrieve all reports, newest first
    Page<Report> findAllByOrderBySubmittedAtDesc(Pageable pageable);

    // Find reports by their processing status
    Page<Report> findByStatusOrderBySubmittedAtDesc(
            ReportStatus status,
            Pageable pageable
    );

    // Find reports belonging to a particular category
    Page<Report> findByCategory_IdOrderBySubmittedAtDesc(
            UUID categoryId,
            Pageable pageable
    );

    // Find reports by category and status
    Page<Report> findByCategory_IdAndStatusOrderBySubmittedAtDesc(
            UUID categoryId,
            ReportStatus status,
            Pageable pageable
    );

    // Retrieve reports submitted by a particular user
    Page<Report> findByReporter_IdOrderBySubmittedAtDesc(
            UUID reporterId,
            Pageable pageable
    );

    // Retrieve anonymous reports
    Page<Report> findByAnonymousTrueOrderBySubmittedAtDesc(
            Pageable pageable
    );

    // Search reports by title or description
    Page<Report> findByTitleContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
            String titleKeyword,
            String descriptionKeyword,
            Pageable pageable
    );

    // Retrieve reports by status
    List<Report> findByStatus(ReportStatus status);

    // Check whether a report belongs to a particular reporter
    boolean existsByIdAndReporter_Id(
            UUID reportId,
            UUID reporterId
    );

    // Find a report belonging to a particular reporter
    Optional<Report> findByIdAndReporter_Id(
            UUID reportId,
            UUID reporterId
    );

    // Count reports by processing status
    long countByStatus(ReportStatus status);

    // Count reports submitted by a particular reporter
    long countByReporter_Id(UUID reporterId);

    // Count reports submitted by a reporter in a given status
    long countByReporter_IdAndStatus(UUID reporterId, ReportStatus status);

    // Count reports submitted by a reporter across multiple statuses
    long countByReporter_IdAndStatusIn(
            UUID reporterId,
            Collection<ReportStatus> statuses
    );

    // Count anonymous reports
    long countByAnonymousTrue();

    // Find a report by its unique human-readable reference
    Optional<Report> findByReportReference(String reportReference);

    // Check whether a report reference already exists
    boolean existsByReportReference(String reportReference);
}