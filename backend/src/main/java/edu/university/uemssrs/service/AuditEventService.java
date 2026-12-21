package edu.university.uemssrs.service;

import edu.university.uemssrs.entity.AuditEvent;
import edu.university.uemssrs.repository.AuditEventRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**

 Service responsible for managing and retrieving audit events.



 Provides operations for:



 Retrieving audit events by user.



 Filtering events by action and entity.



 Retrieving events within date ranges.



 Counting audit events.



 Saving new audit events.
 */
@Service
@Transactional(readOnly = true)
public class AuditEventService {

    private final AuditEventRepository auditEventRepository;

    /**

     Constructor-based dependency injection.
     */
    public AuditEventService(
            AuditEventRepository auditEventRepository
    ) {
        this.auditEventRepository = auditEventRepository;
    }

    /**

     Retrieve audit events associated with a specific user.
     */
    public Page<AuditEvent> findByUserId(
            UUID userId,
            Pageable pageable
    ) {
        return auditEventRepository
                .findByUser_IdOrderByOccurredAtDesc(
                        userId,
                        pageable
                );
    }

    /**

     Retrieve audit events by action.
     */
    public Page<AuditEvent> findByAction(
            String action,
            Pageable pageable
    ) {
        return auditEventRepository
                .findByActionOrderByOccurredAtDesc(
                        action,
                        pageable
                );
    }

    /**

     Retrieve events associated with a specific entity.
     */
    public List<AuditEvent> findByEntity(
            String entityType,
            String entityId
    ) {
        return auditEventRepository
                .findByEntityTypeAndEntityIdOrderByOccurredAtDesc(
                        entityType,
                        entityId
                );
    }

    /**

     Retrieve events by entity type.
     */
    public Page<AuditEvent> findByEntityType(
            String entityType,
            Pageable pageable
    ) {
        return auditEventRepository
                .findByEntityTypeOrderByOccurredAtDesc(
                        entityType,
                        pageable
                );
    }

    /**

     Retrieve audit events within a specified date range.
     */
    public Page<AuditEvent> findByDateRange(
            OffsetDateTime startDate,
            OffsetDateTime endDate,
            Pageable pageable
    ) {
        validateDateRange(startDate, endDate);

        return auditEventRepository
                .findByOccurredAtBetweenOrderByOccurredAtDesc(
                        startDate,
                        endDate,
                        pageable
                );
    }

    /**

     Retrieve events performed by a specific user

     within a specified date range.
     */
    public Page<AuditEvent> findByUserAndDateRange(
            UUID userId,
            OffsetDateTime startDate,
            OffsetDateTime endDate,
            Pageable pageable
    ) {
        validateDateRange(startDate, endDate);

        return auditEventRepository
                .findByUser_IdAndOccurredAtBetweenOrderByOccurredAtDesc(
                        userId,
                        startDate,
                        endDate,
                        pageable
                );
    }

    /**

     Count audit events associated with a user.
     */
    public long countByUserId(UUID userId) {
        return auditEventRepository.countByUser_Id(userId);
    }

    /**

     Count audit events by action.
     */
    public long countByAction(String action) {
        return auditEventRepository.countByAction(action);
    }

    /**

     Count events associated with a specific entity.
     */
    public long countByEntity(
            String entityType,
            String entityId
    ) {
        return auditEventRepository
                .countByEntityTypeAndEntityId(
                        entityType,
                        entityId
                );
    }

    /**

     Retrieve all audit events, newest first.
     */
    public Page<AuditEvent> findAll(Pageable pageable) {
        return auditEventRepository
                .findAllByOrderByOccurredAtDesc(pageable);
    }

    /**

     Save a new audit event.
     */
    @Transactional
    public AuditEvent save(AuditEvent auditEvent) {

        if (auditEvent == null) {
            throw new IllegalArgumentException(
                    "Audit event must not be null."
            );
        }

        return auditEventRepository.save(auditEvent);
    }

    /**

     Validate a date range before executing repository queries.
     */
    private void validateDateRange(
            OffsetDateTime startDate,
            OffsetDateTime endDate
    ) {

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Start date and end date must not be null."
            );
        }

        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException(
                    "Start date must not be after end date."
            );
        }
    }
}