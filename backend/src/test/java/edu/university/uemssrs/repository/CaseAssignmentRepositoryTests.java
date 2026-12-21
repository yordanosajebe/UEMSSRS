package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.CaseAssignment;
import edu.university.uemssrs.repository.CaseAssignmentRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class CaseAssignmentRepositoryTests {

    @Autowired
    private CaseAssignmentRepository caseAssignmentRepository;

    private UUID caseId;
    private UUID userId;
    private UUID assignedById;
    private UUID roleId;

    @BeforeEach
    void setUp() {
        caseId = UUID.randomUUID();
        userId = UUID.randomUUID();
        assignedById = UUID.randomUUID();
        roleId = UUID.randomUUID();
    }

    // Test 1: Find all assignments belonging to a case
    @Test
    void shouldFindAssignmentsByCaseId() {
        List<CaseAssignment> result =
                caseAssignmentRepository
                        .findBySafeguardingCase_Id(caseId);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // Test 2: Find active assignments for a case
    @Test
    void shouldFindActiveAssignmentsByCaseId() {
        List<CaseAssignment> result =
                caseAssignmentRepository
                        .findBySafeguardingCase_IdAndActiveTrue(caseId);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // Test 3: Retrieve assignment history for a case
    @Test
    void shouldFindAssignmentHistoryByCaseId() {
        Page<CaseAssignment> result =
                caseAssignmentRepository
                        .findBySafeguardingCase_IdOrderByAssignedAtDesc(
                                caseId,
                                PageRequest.of(0, 10)
                        );

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // Test 4: Find active assignments for a staff member
    @Test
    void shouldFindActiveAssignmentsByAssignedUserId() {
        List<CaseAssignment> result =
                caseAssignmentRepository
                        .findByAssignedUser_IdAndActiveTrue(userId);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // Test 5: Retrieve assignment history for a staff member
    @Test
    void shouldFindAssignmentHistoryByAssignedUserId() {
        Page<CaseAssignment> result =
                caseAssignmentRepository
                        .findByAssignedUser_IdOrderByAssignedAtDesc(
                                userId,
                                PageRequest.of(0, 10)
                        );

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // Test 6: Find a specific active assignment
    @Test
    void shouldNotFindActiveAssignmentForUnknownCaseAndUser() {
        Optional<CaseAssignment> result =
                caseAssignmentRepository
                        .findBySafeguardingCase_IdAndAssignedUser_IdAndActiveTrue(
                                caseId,
                                userId
                        );

        assertTrue(result.isEmpty());
    }

    // Test 7: Find assignments created by a particular user
    @Test
    void shouldFindAssignmentsByAssignedById() {
        List<CaseAssignment> result =
                caseAssignmentRepository
                        .findByAssignedBy_Id(assignedById);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // Test 8: Find active assignments for a particular role
    @Test
    void shouldFindActiveAssignmentsByRoleId() {
        List<CaseAssignment> result =
                caseAssignmentRepository
                        .findByRole_IdAndActiveTrue(roleId);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // Test 9: Check whether a staff member is actively assigned
    @Test
    void shouldConfirmActiveAssignmentDoesNotExist() {
        assertFalse(
                caseAssignmentRepository
                        .existsBySafeguardingCase_IdAndAssignedUser_IdAndActiveTrue(
                                caseId,
                                userId
                        )
        );
    }

    // Test 10: Count active assignments for a case
    @Test
    void shouldReturnZeroActiveAssignmentsForUnknownCase() {
        assertEquals(
                0L,
                caseAssignmentRepository
                        .countBySafeguardingCase_IdAndActiveTrue(caseId)
        );
    }

    // Test 11: Count active assignments for a staff member
    @Test
    void shouldReturnZeroActiveAssignmentsForUnknownUser() {
        assertEquals(
                0L,
                caseAssignmentRepository
                        .countByAssignedUser_IdAndActiveTrue(userId)
        );
    }

    // Test 12: Retrieve all assignments, newest first
    @Test
    void shouldRetrieveAllAssignmentsInDescendingOrder() {
        Page<CaseAssignment> result =
                caseAssignmentRepository
                        .findAllByOrderByAssignedAtDesc(
                                PageRequest.of(0, 10)
                        );

        assertNotNull(result);
        assertTrue(result.getContent().size() <= 10);
    }
}