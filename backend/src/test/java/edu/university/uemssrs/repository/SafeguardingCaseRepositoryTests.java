package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.CaseStatus;
import edu.university.uemssrs.entity.SafeguardingCase;
import edu.university.uemssrs.repository.SafeguardingCaseRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class SafeguardingCaseRepositoryTests {

    @Autowired
    private SafeguardingCaseRepository safeguardingCaseRepository;

    private SafeguardingCase caseOne;
    private SafeguardingCase caseTwo;
    private SafeguardingCase caseThree;
    private SafeguardingCase caseFour;
    private SafeguardingCase caseFive;

    @BeforeEach
    void setUp() {

        String unique = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        caseOne = createCase(
                "SC-1-" + unique,
                "Safeguarding Interview Investigation",
                "An investigation involving an interview.",
                CaseStatus.OPEN
        );

        caseTwo = createCase(
                "SC-2-" + unique,
                "Emergency Protection Assessment",
                "A confidential safeguarding assessment.",
                CaseStatus.OPEN
        );

        caseThree = createCase(
                "SC-3-" + unique,
                "Student Welfare Investigation",
                "A student welfare investigation.",
                CaseStatus.OPEN
        );

        caseFour = createCase(
                "SC-4-" + unique,
                "Safeguarding Follow Up",
                "A follow-up concerning student protection.",
                CaseStatus.OPEN
        );

        caseFive = createCase(
                "SC-5-" + unique,
                "Confidential Information Review",
                "Review of confidential information.",
                CaseStatus.OPEN
        );
    }

    private SafeguardingCase createCase(
            String reference,
            String title,
            String summary,
            CaseStatus status
    ) {

        SafeguardingCase safeguardingCase =
                new SafeguardingCase();

        safeguardingCase.setCaseReference(reference);
        safeguardingCase.setTitle(title);
        safeguardingCase.setSummary(summary);
        safeguardingCase.setStatus(status);

        return safeguardingCaseRepository.saveAndFlush(
                safeguardingCase
        );
    }

    @Test
    void shouldFindCaseByCaseReference() {

        Optional<SafeguardingCase> result =
                safeguardingCaseRepository.findByCaseReference(
                        caseOne.getCaseReference()
                );

        assertThat(result).isPresent();

        assertThat(result.get().getId())
                .isEqualTo(caseOne.getId());

        assertThat(result.get().getCaseReference())
                .isEqualTo(caseOne.getCaseReference());
    }

    @Test
    void shouldCheckWhetherCaseReferenceExists() {

        boolean existingReference =
                safeguardingCaseRepository.existsByCaseReference(
                        caseOne.getCaseReference()
                );

        boolean missingReference =
                safeguardingCaseRepository.existsByCaseReference(
                        "NONEXISTENT-" + UUID.randomUUID()
                                .toString()
                                .substring(0, 8)
                );

        assertThat(existingReference).isTrue();
        assertThat(missingReference).isFalse();
    }

    @Test
    void shouldFindCasesByStatusWithPagination() {

        Page<SafeguardingCase> page =
                safeguardingCaseRepository
                        .findByStatusOrderByCreatedAtDesc(
                                CaseStatus.OPEN,
                                PageRequest.of(0, 2)
                        );

        assertThat(page.getTotalElements()).isEqualTo(5);
        assertThat(page.getTotalPages()).isEqualTo(3);
        assertThat(page.getContent()).hasSize(2);

        assertThat(page.getContent())
                .extracting(SafeguardingCase::getStatus)
                .containsOnly(CaseStatus.OPEN);

        assertThat(page.getContent())
                .extracting(SafeguardingCase::getCreatedAt)
                .isSortedAccordingTo(
                        Comparator.reverseOrder()
                );
    }

    @Test
    void shouldFindAllCasesInDescendingCreationDateOrder() {

        Page<SafeguardingCase> page =
                safeguardingCaseRepository
                        .findAllByOrderByCreatedAtDesc(
                                PageRequest.of(0, 5)
                        );

        assertThat(page.getTotalElements()).isEqualTo(5);
        assertThat(page.getContent()).hasSize(5);

        assertThat(page.getContent())
                .extracting(SafeguardingCase::getCreatedAt)
                .isSortedAccordingTo(
                        Comparator.reverseOrder()
                );
    }

    @Test
    void shouldSearchCasesByTitleIgnoringCase() {

        Page<SafeguardingCase> page =
                safeguardingCaseRepository
                        .findByTitleContainingIgnoreCase(
                                "sAFEGUARDING",
                                PageRequest.of(0, 10)
                        );

        assertThat(page.getTotalElements()).isEqualTo(2);

        assertThat(page.getContent())
                .extracting(SafeguardingCase::getId)
                .containsExactlyInAnyOrder(
                        caseOne.getId(),
                        caseFour.getId()
                );
    }

    @Test
    void shouldSearchCasesByTitleOrSummaryIgnoringCase() {

        Page<SafeguardingCase> titleResults =
                safeguardingCaseRepository
                        .findByTitleContainingIgnoreCaseOrSummaryContainingIgnoreCase(
                                "eMERGENCY",
                                "no-match",
                                PageRequest.of(0, 10)
                        );

        assertThat(titleResults.getTotalElements()).isEqualTo(1);

        assertThat(titleResults.getContent())
                .extracting(SafeguardingCase::getId)
                .containsExactly(caseTwo.getId());

        Page<SafeguardingCase> summaryResults =
                safeguardingCaseRepository
                        .findByTitleContainingIgnoreCaseOrSummaryContainingIgnoreCase(
                                "no-match",
                                "cONFIDENTIAL",
                                PageRequest.of(0, 10)
                        );

        assertThat(summaryResults.getTotalElements()).isEqualTo(2);

        assertThat(summaryResults.getContent())
                .extracting(SafeguardingCase::getId)
                .containsExactlyInAnyOrder(
                        caseTwo.getId(),
                        caseFive.getId()
                );
    }

    @Test
    void shouldFindCasesByStatus() {

        List<SafeguardingCase> results =
                safeguardingCaseRepository.findByStatus(
                        CaseStatus.OPEN
                );

        assertThat(results).hasSize(5);

        assertThat(results)
                .extracting(SafeguardingCase::getStatus)
                .containsOnly(CaseStatus.OPEN);
    }

    @Test
    void shouldCountCasesByStatus() {

        long count =
                safeguardingCaseRepository.countByStatus(
                        CaseStatus.OPEN
                );

        assertThat(count).isEqualTo(5);
    }

    @Test
    void shouldCountAllCases() {

        long count = safeguardingCaseRepository.count();

        assertThat(count).isEqualTo(5);
    }

}