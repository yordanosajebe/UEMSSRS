package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.Evidence;
import edu.university.uemssrs.entity.EvidenceStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EvidenceRepository
        extends JpaRepository<Evidence, UUID> {

    // Find evidence attached to a specific safeguarding case.
    List<Evidence> findBySafeguardingCase_IdOrderByUploadedAtDesc(
            UUID caseId
    );

    // Retrieve case evidence with pagination.
    Page<Evidence> findBySafeguardingCase_IdOrderByUploadedAtDesc(
            UUID caseId,
            Pageable pageable
    );

    // Find evidence uploaded by a specific user.
    Page<Evidence> findByUploadedBy_IdOrderByUploadedAtDesc(
            UUID userId,
            Pageable pageable
    );

    // Find evidence by its status.
    List<Evidence> findByStatus(EvidenceStatus status);

    // Find active evidence belonging to a case.
    List<Evidence> findBySafeguardingCase_IdAndStatusOrderByUploadedAtDesc(
            UUID caseId,
            EvidenceStatus status
    );

    // Find evidence using its unique storage key.
    Optional<Evidence> findByStorageKey(String storageKey);

    // Check whether a storage key already exists.
    boolean existsByStorageKey(String storageKey);

    // Count evidence attached to a case.
    long countBySafeguardingCase_Id(UUID caseId);

    // Count evidence uploaded by a user.
    long countByUploadedBy_Id(UUID userId);

    // Retrieve all evidence, newest first.
    Page<Evidence> findAllByOrderByUploadedAtDesc(Pageable pageable);

    // Find evidence attached to a specific report.
    List<Evidence> findByReport_IdOrderByUploadedAtDesc(UUID reportId);

    // Count evidence attached to a report.
    long countByReport_Id(UUID reportId);
}