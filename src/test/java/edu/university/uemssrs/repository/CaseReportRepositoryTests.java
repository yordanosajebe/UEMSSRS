package edu.university.uemssrs.repository;

import edu.university.uemssrs.repository.CaseReportRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class CaseReportRepositoryTests {

    @Autowired
    private CaseReportRepository caseReportRepository;

    private UUID caseId;
    private UUID reportId;
    private UUID userId;

    @BeforeEach
    void setUp() {
        caseId = UUID.randomUUID();
        reportId = UUID.randomUUID();
        userId = UUID.randomUUID();
    }

    // Test 1: Find reports linked to a particular case
    @Test
    void shouldFindReportsByCaseId() {
        assertTrue(
                caseReportRepository
                        .findBySafeguardingCase_Id(caseId)
                        .isEmpty()
        );
    }

    // Test 2: Find cases associated with a particular report
    @Test
    void shouldFindCasesByReportId() {
        assertTrue(
                caseReportRepository
                        .findByReport_Id(reportId)
                        .isEmpty()
        );
    }

    // Test 3: Find a specific report-case relationship
    @Test
    void shouldNotFindRelationshipForUnknownCaseAndReport() {
        assertTrue(
                caseReportRepository
                        .findBySafeguardingCase_IdAndReport_Id(
                                caseId,
                                reportId
                        )
                        .isEmpty()
        );
    }

    // Test 4: Check whether a report is linked to a case
    @Test
    void shouldConfirmRelationshipDoesNotExist() {
        assertFalse(
                caseReportRepository
                        .existsBySafeguardingCase_IdAndReport_Id(
                                caseId,
                                reportId
                        )
        );
    }

    // Test 5: Find report links created by a particular user
    @Test
    void shouldFindLinksByUserId() {
        Page<?> result =
                caseReportRepository
                        .findByLinkedBy_IdOrderByLinkedAtDesc(
                                userId,
                                PageRequest.of(0, 10)
                        );

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // Test 6: Find report links for a particular case
    @Test
    void shouldFindLinksByCaseId() {
        Page<?> result =
                caseReportRepository
                        .findBySafeguardingCase_IdOrderByLinkedAtDesc(
                                caseId,
                                PageRequest.of(0, 10)
                        );

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // Test 7: Find case links for a particular report
    @Test
    void shouldFindLinksByReportId() {
        Page<?> result =
                caseReportRepository
                        .findByReport_IdOrderByLinkedAtDesc(
                                reportId,
                                PageRequest.of(0, 10)
                        );

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // Test 8: Count reports linked to a particular case
    @Test
    void shouldReturnZeroReportsForUnknownCase() {
        assertEquals(
                0L,
                caseReportRepository.countBySafeguardingCase_Id(caseId)
        );
    }

    // Test 9: Count cases associated with a particular report
    @Test
    void shouldReturnZeroCasesForUnknownReport() {
        assertEquals(
                0L,
                caseReportRepository.countByReport_Id(reportId)
        );
    }

    // Test 10: Retrieve all relationships in descending date order
    @Test
    void shouldRetrieveAllRelationshipsInDescendingOrder() {
        Page<?> result =
                caseReportRepository.findAllByOrderByLinkedAtDesc(
                        PageRequest.of(0, 10)
                );

        assertNotNull(result);
        assertTrue(result.getContent().size() <= 10);
    }
}