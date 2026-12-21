package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.CaseStatus;
import edu.university.uemssrs.entity.Communication;
import edu.university.uemssrs.entity.CommunicationStatus;
import edu.university.uemssrs.entity.SafeguardingCase;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.repository.CommunicationRepository;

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
class CommunicationRepositoryTests {

    @Autowired
    private CommunicationRepository communicationRepository;

    @Autowired
    private EntityManager entityManager;

    private User userOne;
    private User userTwo;

    private SafeguardingCase caseOne;
    private SafeguardingCase caseTwo;

    private Communication sentCommunication;
    private Communication readCommunication;
    private Communication archivedCommunication;
    private Communication secondCaseCommunication;

    @BeforeEach
    void setUp() {

        String unique = UUID.randomUUID().toString();

        // Create users.
        userOne = new User(
                "cm1_" + unique,
                "Communication",
                "UserOne",
                "cm1_" + unique + "@example.com",
                "encoded-password-one"
        );

        userTwo = new User(
                "cm2_" + unique,
                "Communication",
                "UserTwo",
                "cm2_" + unique + "@example.com",
                "encoded-password-two"
        );

        entityManager.persist(userOne);
        entityManager.persist(userTwo);

        // Create safeguarding cases.
        caseOne = createCase(
                "CM1-" + unique,
                "First communication test case"
        );

        caseTwo = createCase(
                "CM2-" + unique,
                "Second communication test case"
        );

        // Create SENT communication.
        sentCommunication = createCommunication(
                caseOne,
                userOne,
                userTwo,
                "Initial communication message.",
                CommunicationStatus.SENT
        );

        // Create READ communication.
        readCommunication = createCommunication(
                caseOne,
                userTwo,
                userOne,
                "Read communication message.",
                CommunicationStatus.READ
        );

        // Create ARCHIVED communication.
        archivedCommunication = createCommunication(
                caseOne,
                userOne,
                userTwo,
                "Archived communication message.",
                CommunicationStatus.ARCHIVED
        );

        // Create another communication for the second case.
        secondCaseCommunication = createCommunication(
                caseTwo,
                userTwo,
                userOne,
                "Second case communication message.",
                CommunicationStatus.SENT
        );

        entityManager.flush();
        entityManager.clear();
    }

    private SafeguardingCase createCase(String reference, String title) {

        SafeguardingCase safeguardingCase = new SafeguardingCase();

        safeguardingCase.setCaseReference(reference);
        safeguardingCase.setTitle(title);
        safeguardingCase.setSummary(
                "Communication repository integration test case."
        );

        entityManager.persist(safeguardingCase);

        return safeguardingCase;
    }

    private Communication createCommunication(
            SafeguardingCase safeguardingCase,
            User sender,
            User recipient,
            String message,
            CommunicationStatus status
    ) {

        Communication communication = new Communication();

        communication.setSafeguardingCase(safeguardingCase);
        communication.setSender(sender);
        communication.setRecipient(recipient);
        communication.setMessage(message);
        communication.setConfidential(false);

        if (status == CommunicationStatus.READ) {
            communication.markAsRead();
        } else if (status == CommunicationStatus.ARCHIVED) {
            communication.archive();
        }

        entityManager.persist(communication);

        return communication;
    }

    @Test
    void findBySafeguardingCaseIdOrderBySentAtDescShouldReturnCaseCommunications() {

        Page<Communication> result =
                communicationRepository
                        .findBySafeguardingCase_IdOrderBySentAtDesc(
                                caseOne.getId(),
                                PageRequest.of(0, 10)
                        );

        assertNotNull(result);
        assertEquals(3, result.getTotalElements());

        assertTrue(
                result.getContent().stream().allMatch(
                        communication -> communication.getSafeguardingCase()
                                .getId()
                                .equals(caseOne.getId())
                )
        );
    }

    @Test
    void findBySenderIdOrderBySentAtDescShouldReturnSenderCommunications() {

        Page<Communication> result =
                communicationRepository
                        .findBySender_IdOrderBySentAtDesc(
                                userOne.getId(),
                                PageRequest.of(0, 10)
                        );

        assertNotNull(result);
        assertEquals(2, result.getTotalElements());

        assertTrue(
                result.getContent().stream().allMatch(
                        communication -> communication.getSender()
                                .getId()
                                .equals(userOne.getId())
                )
        );
    }

    @Test
    void findByRecipientIdOrderBySentAtDescShouldReturnRecipientCommunications() {

        Page<Communication> result =
                communicationRepository
                        .findByRecipient_IdOrderBySentAtDesc(
                                userOne.getId(),
                                PageRequest.of(0, 10)
                        );

        assertNotNull(result);
        assertEquals(2, result.getTotalElements());

        assertTrue(
                result.getContent().stream().allMatch(
                        communication -> communication.getRecipient()
                                .getId()
                                .equals(userOne.getId())
                )
        );
    }

    @Test
    void findBySafeguardingCaseIdAndStatusOrderBySentAtDescShouldReturnMatchingStatus() {

        List<Communication> result =
                communicationRepository
                        .findBySafeguardingCase_IdAndStatusOrderBySentAtDesc(
                                caseOne.getId(),
                                CommunicationStatus.ARCHIVED
                        );

        assertEquals(1, result.size());

        assertEquals(
                CommunicationStatus.ARCHIVED,
                result.get(0).getStatus()
        );

        assertEquals(
                archivedCommunication.getId(),
                result.get(0).getId()
        );
    }

    @Test
    void findBySenderIdAndStatusOrderBySentAtDescShouldReturnMatchingCommunications() {

        Page<Communication> result =
                communicationRepository
                        .findBySender_IdAndStatusOrderBySentAtDesc(
                                userOne.getId(),
                                CommunicationStatus.SENT,
                                PageRequest.of(0, 10)
                        );

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());

        assertEquals(
                CommunicationStatus.SENT,
                result.getContent().get(0).getStatus()
        );

        assertEquals(
                sentCommunication.getId(),
                result.getContent().get(0).getId()
        );
    }

    @Test
    void findByRecipientIdAndStatusOrderBySentAtDescShouldReturnMatchingCommunications() {

        Page<Communication> result =
                communicationRepository
                        .findByRecipient_IdAndStatusOrderBySentAtDesc(
                                userOne.getId(),
                                CommunicationStatus.READ,
                                PageRequest.of(0, 10)
                        );

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());

        assertEquals(
                CommunicationStatus.READ,
                result.getContent().get(0).getStatus()
        );

        assertEquals(
                readCommunication.getId(),
                result.getContent().get(0).getId()
        );
    }

    @Test
    void countBySafeguardingCaseIdShouldReturnCorrectCount() {

        long firstCaseCount =
                communicationRepository
                        .countBySafeguardingCase_Id(caseOne.getId());

        long secondCaseCount =
                communicationRepository
                        .countBySafeguardingCase_Id(caseTwo.getId());

        assertEquals(3, firstCaseCount);
        assertEquals(1, secondCaseCount);
    }

    @Test
    void countBySenderIdShouldReturnCorrectCount() {

        long firstUserCount =
                communicationRepository.countBySender_Id(userOne.getId());

        long secondUserCount =
                communicationRepository.countBySender_Id(userTwo.getId());

        assertEquals(2, firstUserCount);
        assertEquals(2, secondUserCount);
    }

    @Test
    void countByRecipientIdShouldReturnCorrectCount() {

        long firstUserCount =
                communicationRepository.countByRecipient_Id(userOne.getId());

        long secondUserCount =
                communicationRepository.countByRecipient_Id(userTwo.getId());

        assertEquals(2, firstUserCount);
        assertEquals(2, secondUserCount);
    }

    @Test
    void findAllByOrderBySentAtDescShouldReturnPaginatedCommunications() {

        Page<Communication> result =
                communicationRepository
                        .findAllByOrderBySentAtDesc(PageRequest.of(0, 100));

        assertNotNull(result);
        assertTrue(result.getTotalElements() >= 4);

        List<UUID> returnedIds = result.getContent()
                .stream()
                .map(Communication::getId)
                .toList();

        assertTrue(returnedIds.contains(sentCommunication.getId()));
        assertTrue(returnedIds.contains(readCommunication.getId()));
        assertTrue(returnedIds.contains(archivedCommunication.getId()));
        assertTrue(returnedIds.contains(secondCaseCommunication.getId()));
    }
}