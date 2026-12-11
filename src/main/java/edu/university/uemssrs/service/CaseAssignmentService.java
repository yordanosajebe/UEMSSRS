package edu.university.uemssrs.service;

import edu.university.uemssrs.entity.CaseAssignment;
import edu.university.uemssrs.entity.SafeguardingCase;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.entity.Role;

import edu.university.uemssrs.repository.CaseAssignmentRepository;
import edu.university.uemssrs.repository.SafeguardingCaseRepository;
import edu.university.uemssrs.repository.UserRepository;
import edu.university.uemssrs.repository.RoleRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class CaseAssignmentService {

    private final CaseAssignmentRepository assignmentRepository;
    private final SafeguardingCaseRepository caseRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    public CaseAssignmentService(
            CaseAssignmentRepository assignmentRepository,
            SafeguardingCaseRepository caseRepository,
            UserRepository userRepository,
            RoleRepository roleRepository
    ) {
        this.assignmentRepository = assignmentRepository;
        this.caseRepository = caseRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
    }

    // --------------------------------------------------
    // 1. CREATE A CASE ASSIGNMENT
    // --------------------------------------------------

    @Transactional
    public CaseAssignment assignCase(
            UUID caseId,
            UUID assignedUserId,
            UUID assignedById,
            UUID roleId,
            String assignmentNotes
    ) {

        validateId(caseId, "Case ID");
        validateId(assignedUserId, "Assigned user ID");
        validateId(assignedById, "Assigning user ID");
        validateId(roleId, "Role ID");
        validateNotes(assignmentNotes);

        SafeguardingCase safeguardingCase = caseRepository
                .findById(caseId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Safeguarding case not found."
                ));

        User assignedUser = userRepository
                .findById(assignedUserId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Assigned user not found."
                ));

        User assignedBy = userRepository
                .findById(assignedById)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Assigning user not found."
                ));

        Role role = roleRepository
                .findById(roleId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Assignment role not found."
                ));

        boolean alreadyAssigned =
                assignmentRepository
                        .existsBySafeguardingCase_IdAndAssignedUser_IdAndActiveTrue(
                                caseId,
                                assignedUserId
                        );

        if (alreadyAssigned) {
            throw new IllegalStateException(
                    "This user already has an active assignment for this case."
            );
        }

        CaseAssignment assignment = new CaseAssignment();

        assignment.setSafeguardingCase(safeguardingCase);
        assignment.setAssignedUser(assignedUser);
        assignment.setAssignedBy(assignedBy);
        assignment.setRole(role);

        assignment.setAssignmentNotes(
                assignmentNotes == null || assignmentNotes.isBlank()
                        ? null
                        : assignmentNotes.trim()
        );

        assignment.setActive(true);

        return assignmentRepository.save(assignment);
    }

    // --------------------------------------------------
    // 2. FIND ASSIGNMENT BY ID
    // --------------------------------------------------

    public CaseAssignment findById(UUID assignmentId) {

        validateId(assignmentId, "Assignment ID");

        return assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Case assignment not found."
                ));
    }

    // --------------------------------------------------
    // 3. GET ALL ASSIGNMENTS FOR A CASE
    // --------------------------------------------------

    public List<CaseAssignment> getAssignmentsByCase(UUID caseId) {

        validateId(caseId, "Case ID");

        return assignmentRepository
                .findBySafeguardingCase_Id(caseId);
    }

    // --------------------------------------------------
    // 4. GET ACTIVE ASSIGNMENTS FOR A CASE
    // --------------------------------------------------

    public List<CaseAssignment> getActiveAssignmentsByCase(
            UUID caseId
    ) {

        validateId(caseId, "Case ID");

        return assignmentRepository
                .findBySafeguardingCase_IdAndActiveTrue(caseId);
    }

    // --------------------------------------------------
    // 5. GET CASE ASSIGNMENT HISTORY
    // --------------------------------------------------

    public Page<CaseAssignment> getCaseAssignmentHistory(
            UUID caseId,
            Pageable pageable
    ) {

        validateId(caseId, "Case ID");
        validatePageable(pageable);

        return assignmentRepository
                .findBySafeguardingCase_IdOrderByAssignedAtDesc(
                        caseId,
                        pageable
                );
    }

    // --------------------------------------------------
    // 6. GET ACTIVE ASSIGNMENTS FOR A USER
    // --------------------------------------------------

    public List<CaseAssignment> getActiveAssignmentsByUser(
            UUID userId
    ) {

        validateId(userId, "User ID");

        return assignmentRepository
                .findByAssignedUser_IdAndActiveTrue(userId);
    }

    // --------------------------------------------------
    // 7. GET USER ASSIGNMENT HISTORY
    // --------------------------------------------------

    public Page<CaseAssignment> getUserAssignmentHistory(
            UUID userId,
            Pageable pageable
    ) {

        validateId(userId, "User ID");
        validatePageable(pageable);

        return assignmentRepository
                .findByAssignedUser_IdOrderByAssignedAtDesc(
                        userId,
                        pageable
                );
    }

    // --------------------------------------------------
    // 8. FIND ACTIVE ASSIGNMENT
    // --------------------------------------------------

    public CaseAssignment findActiveAssignment(
            UUID caseId,
            UUID userId
    ) {

        validateId(caseId, "Case ID");
        validateId(userId, "User ID");

        return assignmentRepository
                .findBySafeguardingCase_IdAndAssignedUser_IdAndActiveTrue(
                        caseId,
                        userId
                )
                .orElseThrow(() -> new IllegalArgumentException(
                        "No active assignment found for this user and case."
                ));
    }

    // --------------------------------------------------
    // 9. GET ASSIGNMENTS CREATED BY A USER
    // --------------------------------------------------

    public List<CaseAssignment> getAssignmentsMadeBy(
            UUID assignedById
    ) {

        validateId(assignedById, "Assigning user ID");

        return assignmentRepository
                .findByAssignedBy_Id(assignedById);
    }

    // --------------------------------------------------
    // 10. GET ACTIVE ASSIGNMENTS BY ROLE
    // --------------------------------------------------

    public List<CaseAssignment> getActiveAssignmentsByRole(
            UUID roleId
    ) {

        validateId(roleId, "Role ID");

        return assignmentRepository
                .findByRole_IdAndActiveTrue(roleId);
    }

    // --------------------------------------------------
    // 11. END AN ASSIGNMENT
    // --------------------------------------------------

    @Transactional
    public CaseAssignment endAssignment(
            UUID assignmentId,
            UUID endedById,
            String reason
    ) {

        validateId(assignmentId, "Assignment ID");
        validateId(endedById, "User ending the assignment ID");

        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException(
                    "A reason for ending the assignment is required."
            );
        }

        if (reason.trim().length() > 1000) {
            throw new IllegalArgumentException(
                    "The reason must not exceed 1000 characters."
            );
        }

        CaseAssignment assignment = findById(assignmentId);

        User endedBy = userRepository
                .findById(endedById)
                .orElseThrow(() -> new IllegalArgumentException(
                        "User ending the assignment not found."
                ));

        assignment.endAssignment(endedBy, reason);

        return assignmentRepository.save(assignment);
    }

    // --------------------------------------------------
    // 12. CHECK ACTIVE ASSIGNMENT
    // --------------------------------------------------

    public boolean isUserAssignedToCase(
            UUID caseId,
            UUID userId
    ) {

        validateId(caseId, "Case ID");
        validateId(userId, "User ID");

        return assignmentRepository
                .existsBySafeguardingCase_IdAndAssignedUser_IdAndActiveTrue(
                        caseId,
                        userId
                );
    }

    // --------------------------------------------------
    // 13. COUNT ACTIVE CASE ASSIGNMENTS
    // --------------------------------------------------

    public long countActiveAssignmentsByCase(UUID caseId) {

        validateId(caseId, "Case ID");

        return assignmentRepository
                .countBySafeguardingCase_IdAndActiveTrue(caseId);
    }

    // --------------------------------------------------
    // 14. COUNT ACTIVE USER ASSIGNMENTS
    // --------------------------------------------------

    public long countActiveAssignmentsByUser(UUID userId) {

        validateId(userId, "User ID");

        return assignmentRepository
                .countByAssignedUser_IdAndActiveTrue(userId);
    }

    // --------------------------------------------------
    // 15. GET ALL ASSIGNMENTS WITH PAGINATION
    // --------------------------------------------------

    public Page<CaseAssignment> getAllAssignments(
            Pageable pageable
    ) {

        validatePageable(pageable);

        return assignmentRepository
                .findAllByOrderByAssignedAtDesc(pageable);
    }

    // --------------------------------------------------
    // VALIDATION METHODS
    // --------------------------------------------------

    private void validateId(UUID id, String fieldName) {

        if (id == null) {
            throw new IllegalArgumentException(
                    fieldName + " is required."
            );
        }
    }

    private void validateNotes(String notes) {

        if (notes != null && notes.length() > 1000) {
            throw new IllegalArgumentException(
                    "Assignment notes must not exceed 1000 characters."
            );
        }
    }

    private void validatePageable(Pageable pageable) {

        if (pageable == null) {
            throw new IllegalArgumentException(
                    "Pagination information is required."
            );
        }
    }
}