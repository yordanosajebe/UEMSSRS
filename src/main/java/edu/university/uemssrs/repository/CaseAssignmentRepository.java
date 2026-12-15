package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.CaseAssignment;
import edu.university.uemssrs.entity.SafeguardingCase;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CaseAssignmentRepository
        extends JpaRepository<CaseAssignment, UUID> {

    // Retrieve all assignments belonging to a particular case
    List<CaseAssignment> findBySafeguardingCase_Id(UUID caseId);

    // Retrieve active assignments for a particular case
    List<CaseAssignment> findBySafeguardingCase_IdAndActiveTrue(
            UUID caseId
    );

    // Retrieve assignment history for a case
    Page<CaseAssignment> findBySafeguardingCase_IdOrderByAssignedAtDesc(
            UUID caseId,
            Pageable pageable
    );

    // Retrieve all active assignments belonging to a staff member
    List<CaseAssignment> findByAssignedUser_IdAndActiveTrue(
            UUID userId
    );

    // Retrieve all assignments belonging to a staff member
    Page<CaseAssignment> findByAssignedUser_IdOrderByAssignedAtDesc(
            UUID userId,
            Pageable pageable
    );

    // Find a specific active assignment
    Optional<CaseAssignment> findBySafeguardingCase_IdAndAssignedUser_IdAndActiveTrue(
            UUID caseId,
            UUID userId
    );

    // Retrieve assignments created by a particular user
    List<CaseAssignment> findByAssignedBy_Id(UUID assignedById);

    // Retrieve active assignments for a particular role
    List<CaseAssignment> findByRole_IdAndActiveTrue(UUID roleId);

    // Check whether a staff member is actively assigned to a case
    boolean existsBySafeguardingCase_IdAndAssignedUser_IdAndActiveTrue(
            UUID caseId,
            UUID userId
    );

    // Count active assignments for a particular case
    long countBySafeguardingCase_IdAndActiveTrue(UUID caseId);

    // Count active assignments for a staff member
    long countByAssignedUser_IdAndActiveTrue(UUID userId);

    // Retrieve all assignments, newest first
    Page<CaseAssignment> findAllByOrderByAssignedAtDesc(
            Pageable pageable
    );

    // Retrieve cases actively assigned to a specific officer
    @Query("""
        SELECT ca.safeguardingCase
        FROM CaseAssignment ca
        WHERE ca.assignedUser.id = :userId
          AND ca.active = true
        ORDER BY ca.safeguardingCase.createdAt DESC
        """)
    Page<SafeguardingCase> findActiveAssignedCasesByUserId(
            @Param("userId") UUID userId,
            Pageable pageable
    );
}