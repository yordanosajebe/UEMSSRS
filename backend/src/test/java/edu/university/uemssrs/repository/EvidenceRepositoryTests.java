package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.CaseStatus;
import edu.university.uemssrs.entity.Evidence;
import edu.university.uemssrs.entity.EvidenceStatus;
import edu.university.uemssrs.entity.SafeguardingCase;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.repository.EvidenceRepository;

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
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class EvidenceRepositoryTests {

    @Autowired
    private EvidenceRepository evidenceRepository;

    @Autowired
    private EntityManager entityManager;

    private User uploaderOne;
    private User uploaderTwo;

    private SafeguardingCase caseOne;
    private SafeguardingCase caseTwo;

    private Evidence evidenceOne;
    private Evidence evidenceFour;

    @BeforeEach
    void setUp() {

        String unique = UUID.randomUUID().toString();

        // Create first test user.
        uploaderOne = new User(
                "ev1_" + unique,
                "Evidence",
                "UploaderOne",
                "ev1_" + unique + "@example.com",
                "test-password"
        );

        // Create second test user.
        uploaderTwo = new User(
                "ev2_" + unique,
                "Evidence",
                "UploaderTwo",
                "ev2_" + unique + "@example.com",
                "test-password"
        );

        entityManager.persist(uploaderOne);
        entityManager.persist(uploaderTwo);

        // Create first safeguarding case.
        caseOne = new SafeguardingCase();
        caseOne.setCaseReference("EV1-" + unique);
        caseOne.setTitle("Evidence Repository Test Case One");
        caseOne.setSummary("Test case for evidence repository queries.");
        caseOne.setStatus(CaseStatus.OPEN);

        // Create second safeguarding case.
        caseTwo = new SafeguardingCase();
        caseTwo.setCaseReference("EV2-" + unique);
        caseTwo.setTitle("Evidence Repository Test Case Two");
        caseTwo.setSummary("Second test case for evidence repository queries.");
        caseTwo.setStatus(CaseStatus.OPEN);

        entityManager.persist(caseOne);
        entityManager.persist(caseTwo);

        entityManager.flush();

        // Create evidence records.
        evidenceOne = createEvidence(
                caseOne,
                uploaderOne,
                "document-one.pdf",
                "application/pdf",
                1200L,
                "EV1-FILE-ONE-" + unique,
                EvidenceStatus.ACTIVE
        );

        createEvidence(
                caseOne,
                uploaderOne,
                "document-two.pdf",
                "application/pdf",
                2400L,
                "EV1-FILE-TWO-" + unique,
                EvidenceStatus.ACTIVE
        );

        createEvidence(
                caseOne,
                uploaderTwo,
                "image-one.png",
                "image/png",
                3500L,
                "EV1-FILE-THREE-" + unique,
                EvidenceStatus.ARCHIVED
        );

        evidenceFour = createEvidence(
                caseTwo,
                uploaderTwo,
                "document-three.pdf",
                "application/pdf",
                1800L,
                "EV2-FILE-ONE-" + unique,
                EvidenceStatus.ACTIVE
        );

        entityManager.flush();
        entityManager.clear();
    }

    private Evidence createEvidence(
            SafeguardingCase safeguardingCase,
            User uploadedBy,
            String originalFileName,
            String contentType,
            Long fileSize,
            String storageKey,
            EvidenceStatus status
    ) {

        Evidence evidence = new Evidence();

        evidence.setSafeguardingCase(safeguardingCase);
        evidence.setUploadedBy(uploadedBy);
        evidence.setOriginalFileName(originalFileName);
        evidence.setContentType(contentType);
        evidence.setFileSize(fileSize);
        evidence.setStorageKey(storageKey);
        evidence.setDescription(
                "Repository integration test evidence."
        );

        if (status == EvidenceStatus.ARCHIVED) {
            evidence.archive();
        }

        return evidenceRepository.save(evidence);
    }

    // 1. Find evidence by safeguarding case.
    @Test
    void shouldFindEvidenceBySafeguardingCaseOrderByUploadedAtDesc() {

        List<Evidence> result =
                evidenceRepository
                        .findBySafeguardingCase_IdOrderByUploadedAtDesc(
                                caseOne.getId()
                        );

        assertEquals(3, result.size());
    }

    // 2. Find evidence by safeguarding case with pagination.
    @Test
    void shouldFindEvidenceBySafeguardingCaseWithPagination() {

        Page<Evidence> result =
                evidenceRepository
                        .findBySafeguardingCase_IdOrderByUploadedAtDesc(
                                caseOne.getId(),
                                PageRequest.of(0, 2)
                        );

        assertEquals(3, result.getTotalElements());
        assertEquals(2, result.getContent().size());
        assertTrue(result.hasNext());
    }

    // 3. Find evidence uploaded by a specific user.
    @Test
    void shouldFindEvidenceByUploaderWithPagination() {

        Page<Evidence> result =
                evidenceRepository
                        .findByUploadedBy_IdOrderByUploadedAtDesc(
                                uploaderOne.getId(),
                                PageRequest.of(0, 10)
                        );

        assertEquals(2, result.getTotalElements());

        assertTrue(
                result.getContent().stream()
                        .allMatch(evidence ->
                                evidence.getUploadedBy().getId()
                                        .equals(uploaderOne.getId())
                        )
        );
    }

    // 4. Find evidence by status.
    @Test
    void shouldFindEvidenceByStatus() {

        List<Evidence> activeEvidence =
                evidenceRepository.findByStatus(
                        EvidenceStatus.ACTIVE
                );

        List<Evidence> archivedEvidence =
                evidenceRepository.findByStatus(
                        EvidenceStatus.ARCHIVED
                );

        assertEquals(3, activeEvidence.size());
        assertEquals(1, archivedEvidence.size());
    }

    // 5. Find evidence by case and status.
    @Test
    void shouldFindEvidenceByCaseAndStatusOrderByUploadedAtDesc() {

        List<Evidence> result =
                evidenceRepository
                        .findBySafeguardingCase_IdAndStatusOrderByUploadedAtDesc(
                                caseOne.getId(),
                                EvidenceStatus.ACTIVE
                        );

        assertEquals(2, result.size());

        assertTrue(
                result.stream()
                        .allMatch(evidence ->
                                evidence.getStatus() == EvidenceStatus.ACTIVE
                        )
        );
    }

    // 6. Find evidence by storage key.
    @Test
    void shouldFindEvidenceByStorageKey() {

        String storageKey = evidenceOne.getStorageKey();

        var result =
                evidenceRepository.findByStorageKey(storageKey);

        assertTrue(result.isPresent());

        assertEquals(
                storageKey,
                result.get().getStorageKey()
        );
    }

    // 7. Check whether a storage key exists.
    @Test
    void shouldCheckWhetherStorageKeyExists() {

        assertTrue(
                evidenceRepository.existsByStorageKey(
                        evidenceOne.getStorageKey()
                )
        );

        assertFalse(
                evidenceRepository.existsByStorageKey(
                        "NON-EXISTENT-" + UUID.randomUUID()
                )
        );
    }

    // 8. Count evidence attached to a safeguarding case.
    @Test
    void shouldCountEvidenceBySafeguardingCase() {

        assertEquals(
                3L,
                evidenceRepository.countBySafeguardingCase_Id(
                        caseOne.getId()
                )
        );

        assertEquals(
                1L,
                evidenceRepository.countBySafeguardingCase_Id(
                        caseTwo.getId()
                )
        );
    }

    // 9. Count evidence uploaded by a user.
    @Test
    void shouldCountEvidenceByUploader() {

        assertEquals(
                2L,
                evidenceRepository.countByUploadedBy_Id(
                        uploaderOne.getId()
                )
        );

        assertEquals(
                2L,
                evidenceRepository.countByUploadedBy_Id(
                        uploaderTwo.getId()
                )
        );
    }

    // 10. Find all evidence with pagination.
    @Test
    void shouldFindAllEvidenceOrderByUploadedAtDescWithPagination() {

        Page<Evidence> result =
                evidenceRepository.findAllByOrderByUploadedAtDesc(
                        PageRequest.of(0, 10)
                );

        assertTrue(result.getTotalElements() >= 4);

        assertTrue(
                result.getContent().stream()
                        .anyMatch(evidence ->
                                evidence.getStorageKey()
                                        .equals(evidenceOne.getStorageKey())
                        )
        );

        assertTrue(
                result.getContent().stream()
                        .anyMatch(evidence ->
                                evidence.getStorageKey()
                                        .equals(evidenceFour.getStorageKey())
                        )
        );
    }

}