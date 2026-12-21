package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.CaseStatus;
import edu.university.uemssrs.entity.Decision;
import edu.university.uemssrs.entity.DecisionType;
import edu.university.uemssrs.entity.SafeguardingCase;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.repository.DecisionRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class DecisionRepositoryTests {

    @Autowired
    private DecisionRepository decisionRepository;

    @Autowired
    private EntityManager entityManager;

    private User userOne;
    private User userTwo;

    private SafeguardingCase caseOne;
    private SafeguardingCase caseTwo;

    private Decision decisionOne;
    private Decision decisionTwo;
    private Decision decisionThree;
    private Decision decisionFour;

    private String unique;

    @BeforeEach
    void setUp() {

        unique = UUID.randomUUID().toString();

        // Create users.
        userOne = new User(
                "dc1_" + unique,
                "Decision",
                "UserOne",
                "dc1_" + unique + "@example.com",
                "encoded-password-one"
        );

        userTwo = new User(
                "dc2_" + unique,
                "Decision",
                "UserTwo",
                "dc2_" + unique + "@example.com",
                "encoded-password-two"
        );

        entityManager.persist(userOne);
        entityManager.persist(userTwo);

        // Create safeguarding cases.
        caseOne = createCase(
                "DC1-" + unique,
                "First decision test case"
        );

        caseTwo = createCase(
                "DC2-" + unique,
                "Second decision test case"
        );

        // Create decisions for the first case.
        decisionOne = createDecision(
                caseOne,
                userOne,
                DecisionType.NO_FURTHER_ACTION,
                "No further action is required.",
                "DEC-001-" + unique
        );

        decisionTwo = createDecision(
                caseOne,
                userTwo,
                DecisionType.RESOLVED,
                "The safeguarding matter has been resolved.",
                "DEC-002-" + unique
        );

        decisionThree = createDecision(
                caseOne,
                userOne,
                DecisionType.REFERRED_FOR_FURTHER_REVIEW,
                "The matter requires additional review.",
                "DEC-003-" + unique
        );

        // Create a decision for the second case.
        decisionFour = createDecision(
                caseTwo,
                userTwo,
                DecisionType.POLICY_ACTION_REQUIRED,
                "Further policy action is required.",
                "DEC-004-" + unique
        );

        entityManager.flush();
        entityManager.clear();
    }

    private SafeguardingCase createCase(String reference, String title) {

        SafeguardingCase safeguardingCase = new SafeguardingCase();

        safeguardingCase.setCaseReference(reference);
        safeguardingCase.setTitle(title);
        safeguardingCase.setSummary(
                "Decision repository integration test case."
        );

        entityManager.persist(safeguardingCase);

        return safeguardingCase;
    }

    private Decision createDecision(
            SafeguardingCase safeguardingCase,
            User decidedBy,
            DecisionType decisionType,
            String rationale,
            String decisionReference
    ) {

        Decision decision = new Decision();

        decision.setSafeguardingCase(safeguardingCase);
        decision.setDecidedBy(decidedBy);
        decision.setDecisionType(decisionType);
        decision.setRationale(rationale);
        decision.setDecisionReference(decisionReference);
        decision.setAdministrativeNotes(
                "Created for repository integration testing."
        );

        entityManager.persist(decision);

        return decision;
    }

    @Test
    void findBySafeguardingCaseIdOrderByDecidedAtDescShouldReturnCaseDecisions() {

        List<Decision> result =
                decisionRepository
                        .findBySafeguardingCase_IdOrderByDecidedAtDesc(
                                caseOne.getId()
                        );

        assertNotNull(result);
        assertEquals(3, result.size());

        assertTrue(
                result.stream().allMatch(
                        decision -> decision.getSafeguardingCase()
                                .getId()
                                .equals(caseOne.getId())
                )
        );
    }

    @Test
    void findBySafeguardingCaseIdOrderByDecidedAtDescWithPageableShouldReturnPage() {

        Page<Decision> result =
                decisionRepository
                        .findBySafeguardingCase_IdOrderByDecidedAtDesc(
                                caseOne.getId(),
                                PageRequest.of(0, 2)
                        );

        assertNotNull(result);
        assertEquals(3, result.getTotalElements());
        assertEquals(2, result.getContent().size());
        assertEquals(0, result.getNumber());

        assertTrue(
                result.getContent().stream().allMatch(
                        decision -> decision.getSafeguardingCase()
                                .getId()
                                .equals(caseOne.getId())
                )
        );
    }

    @Test
    void findByDecidedByIdOrderByDecidedAtDescShouldReturnUserDecisions() {

        Page<Decision> result =
                decisionRepository
                        .findByDecidedBy_IdOrderByDecidedAtDesc(
                                userOne.getId(),
                                PageRequest.of(0, 10)
                        );

        assertNotNull(result);
        assertEquals(2, result.getTotalElements());

        assertTrue(
                result.getContent().stream().allMatch(
                        decision -> decision.getDecidedBy()
                                .getId()
                                .equals(userOne.getId())
                )
        );
    }

    @Test
    void findByDecisionTypeOrderByDecidedAtDescShouldReturnMatchingDecisions() {

        List<Decision> result =
                decisionRepository
                        .findByDecisionTypeOrderByDecidedAtDesc(
                                DecisionType.NO_FURTHER_ACTION
                        );

        assertNotNull(result);
        assertEquals(1, result.size());

        assertEquals(
                DecisionType.NO_FURTHER_ACTION,
                result.get(0).getDecisionType()
        );

        assertEquals(
                decisionOne.getId(),
                result.get(0).getId()
        );
    }

    @Test
    void findBySafeguardingCaseIdAndDecisionTypeShouldReturnMatchingDecisions() {

        List<Decision> result =
                decisionRepository
                        .findBySafeguardingCase_IdAndDecisionTypeOrderByDecidedAtDesc(
                                caseOne.getId(),
                                DecisionType.RESOLVED
                        );

        assertNotNull(result);
        assertEquals(1, result.size());

        assertEquals(
                DecisionType.RESOLVED,
                result.get(0).getDecisionType()
        );

        assertEquals(
                decisionTwo.getId(),
                result.get(0).getId()
        );
    }

    @Test
    void findByDecisionReferenceShouldReturnMatchingDecision() {

        Optional<Decision> result =
                decisionRepository.findByDecisionReference(
                        decisionThree.getDecisionReference()
                );

        assertTrue(result.isPresent());

        assertEquals(
                decisionThree.getId(),
                result.get().getId()
        );
    }

    @Test
    void existsByDecisionReferenceShouldReturnCorrectResult() {

        assertTrue(
                decisionRepository.existsByDecisionReference(
                        decisionOne.getDecisionReference()
                )
        );

        assertFalse(
                decisionRepository.existsByDecisionReference(
                        "UNKNOWN-" + unique
                )
        );
    }

    @Test
    void countBySafeguardingCaseIdShouldReturnCorrectCount() {

        long firstCaseCount =
                decisionRepository.countBySafeguardingCase_Id(
                        caseOne.getId()
                );

        long secondCaseCount =
                decisionRepository.countBySafeguardingCase_Id(
                        caseTwo.getId()
                );

        assertEquals(3, firstCaseCount);
        assertEquals(1, secondCaseCount);
    }

    @Test
    void countByDecidedByIdShouldReturnCorrectCount() {

        long firstUserCount =
                decisionRepository.countByDecidedBy_Id(userOne.getId());

        long secondUserCount =
                decisionRepository.countByDecidedBy_Id(userTwo.getId());

        assertEquals(2, firstUserCount);
        assertEquals(2, secondUserCount);
    }

    @Test
    void findAllByOrderByDecidedAtDescShouldReturnPaginatedDecisions() {

        Page<Decision> result =
                decisionRepository.findAllByOrderByDecidedAtDesc(
                        PageRequest.of(0, 100)
                );

        assertNotNull(result);
        assertTrue(result.getTotalElements() >= 4);

        List<UUID> returnedIds = result.getContent()
                .stream()
                .map(Decision::getId)
                .toList();

        assertTrue(returnedIds.contains(decisionOne.getId()));
        assertTrue(returnedIds.contains(decisionTwo.getId()));
        assertTrue(returnedIds.contains(decisionThree.getId()));
        assertTrue(returnedIds.contains(decisionFour.getId()));
    }

}