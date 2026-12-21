package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.InvestigationActivity;
import edu.university.uemssrs.entity.InvestigationActivityType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface InvestigationActivityRepository
        extends JpaRepository<InvestigationActivity, UUID> {

    // Find investigation activities for a specific case.
    List<InvestigationActivity>
    findBySafeguardingCase_IdOrderByActivityDateDesc(UUID caseId);

    // Retrieve case activities with pagination.
    Page<InvestigationActivity>
    findBySafeguardingCase_IdOrderByActivityDateDesc(
            UUID caseId,
            Pageable pageable
    );

    // Find activities performed by a specific user.
    Page<InvestigationActivity>
    findByPerformedBy_IdOrderByActivityDateDesc(
            UUID userId,
            Pageable pageable
    );

    // Find activities by their type.
    List<InvestigationActivity>
    findByActivityTypeOrderByActivityDateDesc(
            InvestigationActivityType activityType
    );

    // Find activities for a specific case and activity type.
    List<InvestigationActivity>
    findBySafeguardingCase_IdAndActivityTypeOrderByActivityDateDesc(
            UUID caseId,
            InvestigationActivityType activityType
    );

    // Find activities within a date-time range.
    List<InvestigationActivity>
    findBySafeguardingCase_IdAndActivityDateBetweenOrderByActivityDateDesc(
            UUID caseId,
            OffsetDateTime startDate,
            OffsetDateTime endDate
    );

    // Count activities associated with a case.
    long countBySafeguardingCase_Id(UUID caseId);

    // Count activities performed by a user.
    long countByPerformedBy_Id(UUID userId);

    // Retrieve all investigation activities, newest first.
    Page<InvestigationActivity>
    findAllByOrderByActivityDateDesc(Pageable pageable);
}