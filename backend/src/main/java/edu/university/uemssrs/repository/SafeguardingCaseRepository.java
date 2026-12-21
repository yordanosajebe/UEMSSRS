package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.SafeguardingCase;
import edu.university.uemssrs.entity.CaseStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SafeguardingCaseRepository
        extends JpaRepository<SafeguardingCase, UUID> {

    // Find a case using its unique reference
    Optional<SafeguardingCase> findByCaseReference(String caseReference);

    // Check whether a case reference already exists
    boolean existsByCaseReference(String caseReference);

    // Retrieve cases by status with pagination
    Page<SafeguardingCase> findByStatusOrderByCreatedAtDesc(
            CaseStatus status,
            Pageable pageable
    );

    // Retrieve all cases, newest first
    Page<SafeguardingCase> findAllByOrderByCreatedAtDesc(
            Pageable pageable
    );

    // Search cases by title
    Page<SafeguardingCase> findByTitleContainingIgnoreCase(
            String keyword,
            Pageable pageable
    );

    // Search cases by title or summary
    Page<SafeguardingCase> findByTitleContainingIgnoreCaseOrSummaryContainingIgnoreCase(
            String titleKeyword,
            String summaryKeyword,
            Pageable pageable
    );

    // Retrieve cases by their status
    List<SafeguardingCase> findByStatus(CaseStatus status);

    // Count cases by status
    long countByStatus(CaseStatus status);

    // Find a case using its unique reference (case-insensitive)
    Optional<SafeguardingCase> findByCaseReferenceIgnoreCase(String caseReference);

    // Find cases associated with a reporter email
    List<SafeguardingCase> findByReporterEmailIgnoreCaseOrderByCreatedAtDesc(String reporterEmail);

    // Count all cases
    long count();

}