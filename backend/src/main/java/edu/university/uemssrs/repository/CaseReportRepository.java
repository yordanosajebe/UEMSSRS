package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.CaseReport;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CaseReportRepository
        extends JpaRepository<CaseReport, UUID> {

    // Retrieve all reports linked to a particular case
    List<CaseReport> findBySafeguardingCase_Id(UUID caseId);

    // Retrieve all cases associated with a particular report
    List<CaseReport> findByReport_Id(UUID reportId);

    // Find a specific report-case relationship
    Optional<CaseReport> findBySafeguardingCase_IdAndReport_Id(
            UUID caseId,
            UUID reportId
    );

    // Check whether a report is already linked to a case
    boolean existsBySafeguardingCase_IdAndReport_Id(
            UUID caseId,
            UUID reportId
    );

    // Retrieve report links created by a particular user
    Page<CaseReport> findByLinkedBy_IdOrderByLinkedAtDesc(
            UUID userId,
            Pageable pageable
    );

    // Retrieve all report links for a case, newest first
    Page<CaseReport> findBySafeguardingCase_IdOrderByLinkedAtDesc(
            UUID caseId,
            Pageable pageable
    );

    // Retrieve all case links for a report, newest first
    Page<CaseReport> findByReport_IdOrderByLinkedAtDesc(
            UUID reportId,
            Pageable pageable
    );

    // Count reports linked to a particular case
    long countBySafeguardingCase_Id(UUID caseId);

    // Count cases associated with a particular report
    long countByReport_Id(UUID reportId);

    // Retrieve all relationships, newest first
    Page<CaseReport> findAllByOrderByLinkedAtDesc(
            Pageable pageable
    );
}