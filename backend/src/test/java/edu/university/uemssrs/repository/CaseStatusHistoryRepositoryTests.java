package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.CaseStatus;
import edu.university.uemssrs.entity.CaseStatusHistory;
import edu.university.uemssrs.entity.SafeguardingCase;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.repository.CaseStatusHistoryRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class CaseStatusHistoryRepositoryTests {

    @Autowired
    private CaseStatusHistoryRepository caseStatusHistoryRepository;

    @Autowired
    private EntityManager entityManager;

    private User userOne;
    private User userTwo;

    private SafeguardingCase caseOne;
    private SafeguardingCase caseTwo;

    @BeforeEach
    void setUp() {

        String unique = UUID.randomUUID().toString();

        // Create users using usernames shorter than the database limit.
        userOne = new User(
                "hs1_" + unique,
                "History",
                "UserOne",
                "hs1_" + unique + "@example.com",
                "encoded-password-one"
        );

        userTwo = new User(
                "hs2_" + unique,
                "History",
                "UserTwo",
                "hs2_" + unique + "@example.com",
                "encoded-password-two"
        );

        entityManager.persist(userOne);
        entityManager.persist(userTwo);

        // Create safeguarding cases using short, unique case references.
        caseOne = createCase(
                "CH1-" + unique,
                "First safeguarding case"
        );

        caseTwo = createCase(
                "CH2-" + unique,
                "Second safeguarding case"
        );

        // Create three history records for the first case.
        createHistory(
                caseOne,
                null,
                CaseStatus.OPEN,
                userOne,
                "Initial case creation"
        );

        createHistory(
                caseOne,
                CaseStatus.OPEN,
                CaseStatus.UNDER_REVIEW,
                userTwo,
                "Case moved to review"
        );

        createHistory(
                caseOne,
                CaseStatus.UNDER_REVIEW,
                CaseStatus.INVESTIGATION,
                userOne,
                "Investigation started"
        );

        // Create one history record for the second case.
        createHistory(
                caseTwo,
                null,
                CaseStatus.OPEN,
                userTwo,
                "Second case created"
        );

        // Ensure all records are written to PostgreSQL before testing.
        entityManager.flush();
        entityManager.clear();
    }

    private SafeguardingCase createCase(String reference, String title) {

        SafeguardingCase safeguardingCase = new SafeguardingCase();

        safeguardingCase.setCaseReference(reference);
        safeguardingCase.setTitle(title);
        safeguardingCase.setSummary("Repository integration test case.");

        entityManager.persist(safeguardingCase);

        return safeguardingCase;
    }

    private void createHistory(
            SafeguardingCase safeguardingCase,
            CaseStatus previousStatus,
            CaseStatus newStatus,
            User changedBy,
            String reason
    ) {

        CaseStatusHistory history = new CaseStatusHistory();

        history.setSafeguardingCase(safeguardingCase);
        history.setPreviousStatus(previousStatus);
        history.setNewStatus(newStatus);
        history.setChangedBy(changedBy);
        history.setChangeReason(reason);

        entityManager.persist(history);
    }

    @Test
    void findBySafeguardingCaseIdOrderByChangedAtDescShouldReturnCaseHistory() {

        List<CaseStatusHistory> history =
                caseStatusHistoryRepository
                        .findBySafeguardingCase_IdOrderByChangedAtDesc(caseOne.getId());

        assertNotNull(history);
        assertEquals(3, history.size());

        assertTrue(
                history.stream().allMatch(
                        record -> record.getSafeguardingCase()
                                .getId()
                                .equals(caseOne.getId())
                )
        );
    }

    @Test
    void findBySafeguardingCaseIdOrderByChangedAtDescWithPageableShouldReturnPage() {

        Page<CaseStatusHistory> historyPage =
                caseStatusHistoryRepository
                        .findBySafeguardingCase_IdOrderByChangedAtDesc(
                                caseOne.getId(),
                                PageRequest.of(0, 2)
                        );

        assertNotNull(historyPage);
        assertEquals(3, historyPage.getTotalElements());
        assertEquals(2, historyPage.getContent().size());
        assertEquals(0, historyPage.getNumber());

        assertTrue(
                historyPage.getContent().stream().allMatch(
                        record -> record.getSafeguardingCase()
                                .getId()
                                .equals(caseOne.getId())
                )
        );
    }

    @Test
    void findByChangedByIdOrderByChangedAtDescShouldReturnUserHistory() {

        List<CaseStatusHistory> history =
                caseStatusHistoryRepository
                        .findByChangedBy_IdOrderByChangedAtDesc(userOne.getId());

        assertNotNull(history);
        assertEquals(2, history.size());

        assertTrue(
                history.stream().allMatch(
                        record -> record.getChangedBy()
                                .getId()
                                .equals(userOne.getId())
                )
        );
    }

    @Test
    void countBySafeguardingCaseIdShouldReturnCorrectCount() {

        long count =
                caseStatusHistoryRepository
                        .countBySafeguardingCase_Id(caseOne.getId());

        assertEquals(3, count);

        long secondCaseCount =
                caseStatusHistoryRepository
                        .countBySafeguardingCase_Id(caseTwo.getId());

        assertEquals(1, secondCaseCount);
    }

    @Test
    void findAllByOrderByChangedAtDescShouldReturnPaginatedHistory() {

        Page<CaseStatusHistory> historyPage =
                caseStatusHistoryRepository
                        .findAllByOrderByChangedAtDesc(PageRequest.of(0, 2));

        assertNotNull(historyPage);
        assertEquals(4, historyPage.getTotalElements());
        assertEquals(2, historyPage.getContent().size());
        assertEquals(0, historyPage.getNumber());

        assertTrue(
                historyPage.getContent().stream().allMatch(
                        record -> record.getId() != null
                )
        );
    }

}