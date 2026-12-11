package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.CaseStatus;
import edu.university.uemssrs.entity.InvestigationActivity;
import edu.university.uemssrs.entity.InvestigationActivityType;
import edu.university.uemssrs.entity.SafeguardingCase;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.repository.InvestigationActivityRepository;
import edu.university.uemssrs.repository.SafeguardingCaseRepository;
import edu.university.uemssrs.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class InvestigationActivityRepositoryTests {

    @Autowired
    private InvestigationActivityRepository activityRepository;

    @Autowired
    private SafeguardingCaseRepository safeguardingCaseRepository;

    @Autowired
    private UserRepository userRepository;

    private User userOne;
    private User userTwo;

    private SafeguardingCase caseOne;
    private SafeguardingCase caseTwo;

    private InvestigationActivity activityOne;
    private InvestigationActivity activityTwo;
    private InvestigationActivity activityThree;
    private InvestigationActivity activityFour;
    private InvestigationActivity activityFive;

    private OffsetDateTime baseTime;

    @BeforeEach
    void setUp() {

        String unique = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        // Create users
        userOne = userRepository.saveAndFlush(
                new User(
                        "ia_user1_" + unique,
                        "Investigation",
                        "UserOne",
                        "ia_user1_" + unique + "@example.com",
                        "test-password-hash"
                )
        );

        userTwo = userRepository.saveAndFlush(
                new User(
                        "ia_user2_" + unique,
                        "Investigation",
                        "UserTwo",
                        "ia_user2_" + unique + "@example.com",
                        "test-password-hash"
                )
        );

        // Create safeguarding cases
        caseOne = createCase("IA-CASE-1-" + unique);
        caseTwo = createCase("IA-CASE-2-" + unique);

        baseTime = OffsetDateTime.now().withNano(0);

        /*
         * Case One:
         *
         * activityOne   - 4 days ago
         * activityTwo   - 2 days ago
         * activityThree - 1 day ago
         *
         * Case Two:
         *
         * activityFour  - 3 days ago
         * activityFive  - 5 days ago
         */

        activityOne = createActivity(
                caseOne,
                userOne,
                InvestigationActivityType.DOCUMENT_REVIEW,
                "Reviewed submitted case documents.",
                baseTime.minusDays(4)
        );

        activityTwo = createActivity(
                caseOne,
                userTwo,
                InvestigationActivityType.INTERVIEW,
                "Conducted an interview.",
                baseTime.minusDays(2)
        );

        activityThree = createActivity(
                caseOne,
                userOne,
                InvestigationActivityType.FOLLOW_UP,
                "Completed a follow-up activity.",
                baseTime.minusDays(1)
        );

        activityFour = createActivity(
                caseTwo,
                userTwo,
                InvestigationActivityType.INTERVIEW,
                "Conducted a second case interview.",
                baseTime.minusDays(3)
        );

        activityFive = createActivity(
                caseTwo,
                userOne,
                InvestigationActivityType.DOCUMENT_REVIEW,
                "Reviewed additional supporting documents.",
                baseTime.minusDays(5)
        );
    }

    private SafeguardingCase createCase(String reference) {

        SafeguardingCase safeguardingCase =
                new SafeguardingCase();

        safeguardingCase.setCaseReference(reference);
        safeguardingCase.setTitle(
                "Investigation Activity Test Case " + reference
        );
        safeguardingCase.setStatus(CaseStatus.OPEN);

        return safeguardingCaseRepository.saveAndFlush(
                safeguardingCase
        );
    }

    private InvestigationActivity createActivity(
            SafeguardingCase safeguardingCase,
            User performedBy,
            InvestigationActivityType activityType,
            String description,
            OffsetDateTime activityDate
    ) {

        InvestigationActivity activity =
                new InvestigationActivity();

        activity.setSafeguardingCase(safeguardingCase);
        activity.setPerformedBy(performedBy);
        activity.setActivityType(activityType);
        activity.setDescription(description);
        activity.setActivityDate(activityDate);

        return activityRepository.saveAndFlush(activity);
    }

    @Test
    void shouldFindActivitiesByCaseIdInDescendingDateOrder() {

        List<InvestigationActivity> activities =
                activityRepository
                        .findBySafeguardingCase_IdOrderByActivityDateDesc(
                                caseOne.getId()
                        );

        assertThat(activities)
                .hasSize(3)
                .extracting(InvestigationActivity::getId)
                .containsExactly(
                        activityThree.getId(),
                        activityTwo.getId(),
                        activityOne.getId()
                );
    }

    @Test
    void shouldFindActivitiesByCaseIdWithPagination() {

        Page<InvestigationActivity> page =
                activityRepository
                        .findBySafeguardingCase_IdOrderByActivityDateDesc(
                                caseOne.getId(),
                                PageRequest.of(0, 2)
                        );

        assertThat(page.getTotalElements()).isEqualTo(3);
        assertThat(page.getTotalPages()).isEqualTo(2);
        assertThat(page.getContent())
                .hasSize(2)
                .extracting(InvestigationActivity::getId)
                .containsExactly(
                        activityThree.getId(),
                        activityTwo.getId()
                );
    }

    @Test
    void shouldFindActivitiesByPerformedByIdWithPagination() {

        Page<InvestigationActivity> page =
                activityRepository
                        .findByPerformedBy_IdOrderByActivityDateDesc(
                                userOne.getId(),
                                PageRequest.of(0, 2)
                        );

        assertThat(page.getTotalElements()).isEqualTo(3);
        assertThat(page.getContent())
                .hasSize(2)
                .extracting(InvestigationActivity::getId)
                .containsExactly(
                        activityThree.getId(),
                        activityOne.getId()
                );
    }

    @Test
    void shouldFindActivitiesByActivityTypeInDescendingDateOrder() {

        List<InvestigationActivity> activities =
                activityRepository
                        .findByActivityTypeOrderByActivityDateDesc(
                                InvestigationActivityType.INTERVIEW
                        );

        assertThat(activities)
                .hasSize(2)
                .extracting(InvestigationActivity::getId)
                .containsExactly(
                        activityTwo.getId(),
                        activityFour.getId()
                );
    }

    @Test
    void shouldFindActivitiesByCaseIdAndActivityType() {

        List<InvestigationActivity> activities =
                activityRepository
                        .findBySafeguardingCase_IdAndActivityTypeOrderByActivityDateDesc(
                                caseOne.getId(),
                                InvestigationActivityType.INTERVIEW
                        );

        assertThat(activities)
                .hasSize(1)
                .extracting(InvestigationActivity::getId)
                .containsExactly(activityTwo.getId());
    }

    @Test
    void shouldFindActivitiesWithinDateRange() {

        OffsetDateTime startDate = baseTime.minusDays(3);
        OffsetDateTime endDate = baseTime.minusDays(1);

        List<InvestigationActivity> activities =
                activityRepository
                        .findBySafeguardingCase_IdAndActivityDateBetweenOrderByActivityDateDesc(
                                caseOne.getId(),
                                startDate,
                                endDate
                        );

        assertThat(activities)
                .hasSize(2)
                .extracting(InvestigationActivity::getId)
                .containsExactly(
                        activityThree.getId(),
                        activityTwo.getId()
                );
    }

    @Test
    void shouldCountActivitiesByCaseId() {

        long count =
                activityRepository.countBySafeguardingCase_Id(
                        caseOne.getId()
                );

        assertThat(count).isEqualTo(3);
    }

    @Test
    void shouldCountActivitiesByPerformedById() {

        long count =
                activityRepository.countByPerformedBy_Id(
                        userOne.getId()
                );

        assertThat(count).isEqualTo(3);
    }

    @Test
    void shouldFindAllActivitiesInDescendingDateOrderWithPagination() {

        Page<InvestigationActivity> page =
                activityRepository.findAllByOrderByActivityDateDesc(
                        PageRequest.of(0, 3)
                );

        assertThat(page.getTotalElements()).isEqualTo(5);
        assertThat(page.getTotalPages()).isEqualTo(2);

        assertThat(page.getContent())
                .hasSize(3)
                .extracting(InvestigationActivity::getId)
                .containsExactly(
                        activityThree.getId(),
                        activityTwo.getId(),
                        activityFour.getId()
                );
    }

}