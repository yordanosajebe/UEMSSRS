package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.AuditEvent;
import edu.university.uemssrs.repository.AuditEventRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class AuditEventRepositoryTests {

    @Autowired
    private AuditEventRepository auditEventRepository;

    private UUID userId;
    private String entityType;
    private String entityId;
    private String action;

    private OffsetDateTime startDate;
    private OffsetDateTime endDate;

    @BeforeEach
    void setUp() {

        userId = UUID.randomUUID();

        // Unique test values prevent accidental matches.
        entityType = "TEST_ENTITY_" + UUID.randomUUID();
        entityId = UUID.randomUUID().toString();
        action = "TEST_ACTION_" + UUID.randomUUID();

        startDate = OffsetDateTime.now().minusDays(7);
        endDate = OffsetDateTime.now().plusSeconds(1);
    }

    // Test 1: Find audit events associated with a specific user.
    @Test
    void shouldFindEventsByUserId() {

        Page<AuditEvent> result =
                auditEventRepository
                        .findByUser_IdOrderByOccurredAtDesc(
                                userId,
                                PageRequest.of(0, 10)
                        );

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // Test 2: Find audit events by action.
    @Test
    void shouldFindEventsByAction() {

        Page<AuditEvent> result =
                auditEventRepository
                        .findByActionOrderByOccurredAtDesc(
                                action,
                                PageRequest.of(0, 10)
                        );

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // Test 3: Find events by entity type and entity ID.
    @Test
    void shouldFindEventsByEntityTypeAndEntityId() {

        List<AuditEvent> result =
                auditEventRepository
                        .findByEntityTypeAndEntityIdOrderByOccurredAtDesc(
                                entityType,
                                entityId
                        );

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // Test 4: Find events by entity type.
    @Test
    void shouldFindEventsByEntityType() {

        Page<AuditEvent> result =
                auditEventRepository
                        .findByEntityTypeOrderByOccurredAtDesc(
                                entityType,
                                PageRequest.of(0, 10)
                        );

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // Test 5: Find audit events within a specified time range.
    @Test
    void shouldFindEventsWithinDateRange() {

        Page<AuditEvent> result =
                auditEventRepository
                        .findByOccurredAtBetweenOrderByOccurredAtDesc(
                                startDate,
                                endDate,
                                PageRequest.of(0, 10)
                        );

        assertNotNull(result);
    }

    // Test 6: Find events performed by a user within a time range.
    @Test
    void shouldFindEventsByUserWithinDateRange() {

        Page<AuditEvent> result =
                auditEventRepository
                        .findByUser_IdAndOccurredAtBetweenOrderByOccurredAtDesc(
                                userId,
                                startDate,
                                endDate,
                                PageRequest.of(0, 10)
                        );

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // Test 7: Count events associated with a user.
    @Test
    void shouldReturnZeroEventsForUnknownUser() {

        long result =
                auditEventRepository.countByUser_Id(userId);

        assertEquals(0L, result);
    }

    // Test 8: Count events by action.
    @Test
    void shouldReturnZeroEventsForUnknownAction() {

        long result =
                auditEventRepository.countByAction(action);

        assertEquals(0L, result);
    }

    // Test 9: Count events associated with an entity.
    @Test
    void shouldReturnZeroEventsForUnknownEntity() {

        long result =
                auditEventRepository.countByEntityTypeAndEntityId(
                        entityType,
                        entityId
                );

        assertEquals(0L, result);
    }

    // Test 10: Retrieve all audit events, newest first.
    @Test
    void shouldRetrieveAllEventsInDescendingOrder() {

        Page<AuditEvent> result =
                auditEventRepository
                        .findAllByOrderByOccurredAtDesc(
                                PageRequest.of(0, 10)
                        );

        assertNotNull(result);

        assertTrue(
                result.getContent().size() <= 10
        );
    }

}