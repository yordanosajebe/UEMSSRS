package edu.university.uemssrs.service;

import edu.university.uemssrs.entity.Decision;
import edu.university.uemssrs.entity.DecisionType;
import edu.university.uemssrs.entity.SafeguardingCase;
import edu.university.uemssrs.entity.User;

import edu.university.uemssrs.repository.DecisionRepository;
import edu.university.uemssrs.repository.SafeguardingCaseRepository;
import edu.university.uemssrs.repository.UserRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class DecisionService {

    private final DecisionRepository decisionRepository;
    private final SafeguardingCaseRepository caseRepository;
    private final UserRepository userRepository;

    public DecisionService(
            DecisionRepository decisionRepository,
            SafeguardingCaseRepository caseRepository,
            UserRepository userRepository
    ) {
        this.decisionRepository = decisionRepository;
        this.caseRepository = caseRepository;
        this.userRepository = userRepository;
    }

    // Record a new decision for a safeguarding case.
    public Decision recordDecision(
            UUID caseId,
            UUID decidedById,
            DecisionType decisionType,
            String rationale,
            String decisionReference,
            String administrativeNotes
    ) {
        validateDecisionType(decisionType);
        validateRationale(rationale);
        validateAdministrativeNotes(administrativeNotes);

        if (caseId == null) {
            throw new IllegalArgumentException(
                    "Case ID is required."
            );
        }

        if (decidedById == null) {
            throw new IllegalArgumentException(
                    "Decision-maker ID is required."
            );
        }

        SafeguardingCase safeguardingCase =
                caseRepository.findById(caseId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Safeguarding case not found: " + caseId
                                )
                        );

        User decidedBy = userRepository.findById(decidedById)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "User not found: " + decidedById
                        )
                );

        String normalizedReference =
                normalizeReference(decisionReference);

        if (normalizedReference != null &&
                decisionRepository.existsByDecisionReference(
                        normalizedReference
                )) {
            throw new IllegalArgumentException(
                    "Decision reference already exists."
            );
        }

        Decision decision = new Decision();

        decision.setSafeguardingCase(safeguardingCase);
        decision.setDecidedBy(decidedBy);
        decision.setDecisionType(decisionType);
        decision.setRationale(rationale.trim());
        decision.setDecisionReference(normalizedReference);

        decision.setAdministrativeNotes(
                administrativeNotes == null ||
                        administrativeNotes.isBlank()
                        ? null
                        : administrativeNotes.trim()
        );

        // decidedAt and recordedAt are automatically assigned
        // by the Decision entity's @PrePersist lifecycle method.

        return decisionRepository.save(decision);
    }

    // Find a decision by its ID.
    @Transactional(readOnly = true)
    public Decision findById(UUID decisionId) {
        return decisionRepository.findById(decisionId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Decision not found: " + decisionId
                        )
                );
    }

    // Find a decision using its unique reference.
    @Transactional(readOnly = true)
    public Decision findByDecisionReference(String decisionReference) {
        String normalizedReference =
                normalizeReference(decisionReference);

        if (normalizedReference == null) {
            throw new IllegalArgumentException(
                    "Decision reference is required."
            );
        }

        return decisionRepository
                .findByDecisionReference(normalizedReference)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Decision not found with reference: "
                                        + normalizedReference
                        )
                );
    }

    // Retrieve decisions associated with a case.
    @Transactional(readOnly = true)
    public List<Decision> getDecisionsByCase(UUID caseId) {
        validateCaseExists(caseId);

        return decisionRepository
                .findBySafeguardingCase_IdOrderByDecidedAtDesc(caseId);
    }

    // Retrieve case decisions with pagination.
    @Transactional(readOnly = true)
    public Page<Decision> getDecisionsByCase(
            UUID caseId,
            Pageable pageable
    ) {
        validateCaseExists(caseId);

        return decisionRepository
                .findBySafeguardingCase_IdOrderByDecidedAtDesc(
                        caseId,
                        pageable
                );
    }

    // Retrieve decisions made by a specific user.
    @Transactional(readOnly = true)
    public Page<Decision> getDecisionsByUser(
            UUID userId,
            Pageable pageable
    ) {
        validateUserExists(userId);

        return decisionRepository
                .findByDecidedBy_IdOrderByDecidedAtDesc(
                        userId,
                        pageable
                );
    }

    // Retrieve decisions by decision type.
    @Transactional(readOnly = true)
    public List<Decision> getDecisionsByType(
            DecisionType decisionType
    ) {
        validateDecisionType(decisionType);

        return decisionRepository
                .findByDecisionTypeOrderByDecidedAtDesc(decisionType);
    }

    // Retrieve decisions for a case by decision type.
    @Transactional(readOnly = true)
    public List<Decision> getDecisionsByCaseAndType(
            UUID caseId,
            DecisionType decisionType
    ) {
        validateCaseExists(caseId);
        validateDecisionType(decisionType);

        return decisionRepository
                .findBySafeguardingCase_IdAndDecisionTypeOrderByDecidedAtDesc(
                        caseId,
                        decisionType
                );
    }

    // Count decisions associated with a case.
    @Transactional(readOnly = true)
    public long countDecisionsByCase(UUID caseId) {
        validateCaseExists(caseId);

        return decisionRepository.countBySafeguardingCase_Id(caseId);
    }

    // Count decisions made by a specific user.
    @Transactional(readOnly = true)
    public long countDecisionsByUser(UUID userId) {
        validateUserExists(userId);

        return decisionRepository.countByDecidedBy_Id(userId);
    }

    // Check whether a decision reference exists.
    @Transactional(readOnly = true)
    public boolean decisionReferenceExists(String decisionReference) {
        String normalizedReference =
                normalizeReference(decisionReference);

        if (normalizedReference == null) {
            return false;
        }

        return decisionRepository
                .existsByDecisionReference(normalizedReference);
    }

    // Check whether a decision exists.
    @Transactional(readOnly = true)
    public boolean decisionExists(UUID decisionId) {
        return decisionId != null &&
                decisionRepository.existsById(decisionId);
    }

    // Retrieve all decisions with pagination.
    @Transactional(readOnly = true)
    public Page<Decision> getAllDecisions(Pageable pageable) {
        return decisionRepository
                .findAllByOrderByDecidedAtDesc(pageable);
    }

    // Validate that a safeguarding case exists.
    private void validateCaseExists(UUID caseId) {
        if (caseId == null || !caseRepository.existsById(caseId)) {
            throw new IllegalArgumentException(
                    "Safeguarding case does not exist."
            );
        }
    }

    // Validate that a user exists.
    private void validateUserExists(UUID userId) {
        if (userId == null || !userRepository.existsById(userId)) {
            throw new IllegalArgumentException(
                    "User does not exist."
            );
        }
    }

    // Validate decision type.
    private void validateDecisionType(DecisionType decisionType) {
        if (decisionType == null) {
            throw new IllegalArgumentException(
                    "Decision type is required."
            );
        }
    }

    // Validate decision rationale.
    private void validateRationale(String rationale) {
        if (rationale == null || rationale.isBlank()) {
            throw new IllegalArgumentException(
                    "Decision rationale is required."
            );
        }

        if (rationale.trim().length() > 5000) {
            throw new IllegalArgumentException(
                    "Decision rationale cannot exceed 5000 characters."
            );
        }
    }

    // Validate administrative notes.
    private void validateAdministrativeNotes(String notes) {
        if (notes != null && notes.length() > 3000) {
            throw new IllegalArgumentException(
                    "Administrative notes cannot exceed 3000 characters."
            );
        }
    }

    // Normalize optional decision references.
    private String normalizeReference(String reference) {
        if (reference == null || reference.isBlank()) {
            return null;
        }

        String normalized = reference.trim();

        if (normalized.length() > 100) {
            throw new IllegalArgumentException(
                    "Decision reference cannot exceed 100 characters."
            );
        }

        return normalized;
    }
}