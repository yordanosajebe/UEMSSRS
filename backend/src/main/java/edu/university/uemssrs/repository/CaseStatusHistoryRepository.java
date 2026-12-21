package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.CaseStatusHistory;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CaseStatusHistoryRepository
        extends JpaRepository<CaseStatusHistory, UUID> {

    // Find all status changes for a specific safeguarding case.
    List<CaseStatusHistory> findBySafeguardingCase_IdOrderByChangedAtDesc(
            UUID caseId
    );

    // Retrieve case status history using pagination.
    Page<CaseStatusHistory> findBySafeguardingCase_IdOrderByChangedAtDesc(
            UUID caseId,
            Pageable pageable
    );

    // Find status changes made by a specific user.
    List<CaseStatusHistory> findByChangedBy_IdOrderByChangedAtDesc(
            UUID userId
    );

    // Count the number of status changes for a case.
    long countBySafeguardingCase_Id(UUID caseId);

    // Retrieve all status history, newest first.
    Page<CaseStatusHistory> findAllByOrderByChangedAtDesc(
            Pageable pageable
    );
}