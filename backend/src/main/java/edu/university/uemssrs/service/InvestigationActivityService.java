package edu.university.uemssrs.service;

import edu.university.uemssrs.entity.InvestigationActivity;
import edu.university.uemssrs.entity.InvestigationActivityType;
import edu.university.uemssrs.entity.SafeguardingCase;
import edu.university.uemssrs.entity.User;

import edu.university.uemssrs.repository.InvestigationActivityRepository;
import edu.university.uemssrs.repository.SafeguardingCaseRepository;
import edu.university.uemssrs.repository.UserRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class InvestigationActivityService {

    private final InvestigationActivityRepository activityRepository;
    private final SafeguardingCaseRepository caseRepository;
    private final UserRepository userRepository;

    public InvestigationActivityService(
            InvestigationActivityRepository activityRepository,
            SafeguardingCaseRepository caseRepository,
            UserRepository userRepository
    ) {
        this.activityRepository = activityRepository;
        this.caseRepository = caseRepository;
        this.userRepository = userRepository;
    }

    // Record a new investigation activity.
    public InvestigationActivity recordActivity(
            UUID caseId,
            UUID performedById,
            InvestigationActivityType activityType,
            String description,
            OffsetDateTime activityDate,
            String outcomeNotes
    ) {
        validateActivityType(activityType);
        validateDescription(description);
        validateOutcomeNotes(outcomeNotes);

        SafeguardingCase safeguardingCase = caseRepository.findById(caseId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Safeguarding case not found: " + caseId
                        )
                );

        User performedBy = userRepository.findById(performedById)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "User not found: " + performedById
                        )
                );

        InvestigationActivity activity = new InvestigationActivity();

        activity.setSafeguardingCase(safeguardingCase);
        activity.setPerformedBy(performedBy);
        activity.setActivityType(activityType);
        activity.setDescription(description.trim());
        activity.setActivityDate(activityDate);

        activity.setOutcomeNotes(
                outcomeNotes == null || outcomeNotes.isBlank()
                        ? null
                        : outcomeNotes.trim()
        );

        return activityRepository.save(activity);
    }

    // Find an investigation activity by ID.
    @Transactional(readOnly = true)
    public InvestigationActivity findById(UUID activityId) {
        return activityRepository.findById(activityId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Investigation activity not found: " + activityId
                        )
                );
    }

    // Retrieve all activities associated with a case.
    @Transactional(readOnly = true)
    public List<InvestigationActivity> getActivitiesByCase(UUID caseId) {
        validateCaseExists(caseId);

        return activityRepository
                .findBySafeguardingCase_IdOrderByActivityDateDesc(caseId);
    }

    // Retrieve case activities with pagination.
    @Transactional(readOnly = true)
    public Page<InvestigationActivity> getActivitiesByCase(
            UUID caseId,
            Pageable pageable
    ) {
        validateCaseExists(caseId);

        return activityRepository
                .findBySafeguardingCase_IdOrderByActivityDateDesc(
                        caseId,
                        pageable
                );
    }

    // Retrieve activities performed by a specific user.
    @Transactional(readOnly = true)
    public Page<InvestigationActivity> getActivitiesByPerformer(
            UUID userId,
            Pageable pageable
    ) {
        validateUserExists(userId);

        return activityRepository
                .findByPerformedBy_IdOrderByActivityDateDesc(
                        userId,
                        pageable
                );
    }

    // Retrieve activities by activity type.
    @Transactional(readOnly = true)
    public List<InvestigationActivity> getActivitiesByType(
            InvestigationActivityType activityType
    ) {
        validateActivityType(activityType);

        return activityRepository
                .findByActivityTypeOrderByActivityDateDesc(activityType);
    }

    // Retrieve activities for a case and activity type.
    @Transactional(readOnly = true)
    public List<InvestigationActivity> getActivitiesByCaseAndType(
            UUID caseId,
            InvestigationActivityType activityType
    ) {
        validateCaseExists(caseId);
        validateActivityType(activityType);

        return activityRepository
                .findBySafeguardingCase_IdAndActivityTypeOrderByActivityDateDesc(
                        caseId,
                        activityType
                );
    }

    // Retrieve activities within a case-specific date-time range.
    @Transactional(readOnly = true)
    public List<InvestigationActivity> getActivitiesByDateRange(
            UUID caseId,
            OffsetDateTime startDate,
            OffsetDateTime endDate
    ) {
        validateCaseExists(caseId);

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Start date and end date are required."
            );
        }

        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException(
                    "Start date cannot be after end date."
            );
        }

        return activityRepository
                .findBySafeguardingCase_IdAndActivityDateBetweenOrderByActivityDateDesc(
                        caseId,
                        startDate,
                        endDate
                );
    }

    // Count activities associated with a case.
    @Transactional(readOnly = true)
    public long countActivitiesByCase(UUID caseId) {
        validateCaseExists(caseId);

        return activityRepository.countBySafeguardingCase_Id(caseId);
    }

    // Count activities performed by a user.
    @Transactional(readOnly = true)
    public long countActivitiesByPerformer(UUID userId) {
        validateUserExists(userId);

        return activityRepository.countByPerformedBy_Id(userId);
    }

    // Retrieve all investigation activities with pagination.
    @Transactional(readOnly = true)
    public Page<InvestigationActivity> getAllActivities(Pageable pageable) {
        return activityRepository
                .findAllByOrderByActivityDateDesc(pageable);
    }

    // Check whether an activity exists.
    @Transactional(readOnly = true)
    public boolean activityExists(UUID activityId) {
        return activityRepository.existsById(activityId);
    }

    // Validate that a case exists.
    private void validateCaseExists(UUID caseId) {
        if (caseId == null || !caseRepository.existsById(caseId)) {
            throw new IllegalArgumentException(
                    "Safeguarding case does not exist."
            );
        }
    }

    // Validate that a user exists.
    private void validateUserExists(UUID userId) {
        if (userId == null || !userRepository.existsById(userId)) {
            throw new IllegalArgumentException(
                    "User does not exist."
            );
        }
    }

    // Validate activity type.
    private void validateActivityType(
            InvestigationActivityType activityType
    ) {
        if (activityType == null) {
            throw new IllegalArgumentException(
                    "Investigation activity type is required."
            );
        }
    }

    // Validate activity description.
    private void validateDescription(String description) {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException(
                    "Activity description is required."
            );
        }

        if (description.trim().length() > 3000) {
            throw new IllegalArgumentException(
                    "Activity description cannot exceed 3000 characters."
            );
        }
    }

    // Validate outcome notes.
    private void validateOutcomeNotes(String outcomeNotes) {
        if (outcomeNotes != null && outcomeNotes.length() > 3000) {
            throw new IllegalArgumentException(
                    "Outcome notes cannot exceed 3000 characters."
            );
        }
    }
}