package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.Decision;
import edu.university.uemssrs.entity.DecisionType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DecisionRepository
        extends JpaRepository<Decision, UUID> {

    // Find decisions recorded for a specific safeguarding case.
    List<Decision> findBySafeguardingCase_IdOrderByDecidedAtDesc(
            UUID caseId
    );

    // Retrieve case decisions with pagination.
    Page<Decision> findBySafeguardingCase_IdOrderByDecidedAtDesc(
            UUID caseId,
            Pageable pageable
    );

    // Find decisions made by a specific user.
    Page<Decision> findByDecidedBy_IdOrderByDecidedAtDesc(
            UUID userId,
            Pageable pageable
    );

    // Find decisions by their type.
    List<Decision> findByDecisionTypeOrderByDecidedAtDesc(
            DecisionType decisionType
    );

    // Find decisions for a case by decision type.
    List<Decision> findBySafeguardingCase_IdAndDecisionTypeOrderByDecidedAtDesc(
            UUID caseId,
            DecisionType decisionType
    );

    // Find a decision using its unique reference.
    Optional<Decision> findByDecisionReference(String decisionReference);

    // Check whether a decision reference already exists.
    boolean existsByDecisionReference(String decisionReference);

    // Count decisions recorded for a case.
    long countBySafeguardingCase_Id(UUID caseId);

    // Count decisions made by a user.
    long countByDecidedBy_Id(UUID userId);

    // Retrieve all decisions, newest first.
    Page<Decision> findAllByOrderByDecidedAtDesc(
            Pageable pageable
    );
}