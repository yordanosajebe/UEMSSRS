package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.AuditEvent;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**

 Repository for managing audit event persistence and queries.



 Provides database operations for retrieving, filtering,

 and counting audit events.
 */
@Repository
public interface AuditEventRepository
        extends JpaRepository<AuditEvent, UUID> {

    /**

     Find audit events associated with a specific user.
     */
    Page<AuditEvent> findByUser_IdOrderByOccurredAtDesc(
            UUID userId,
            Pageable pageable
    );

    /**

     Find audit events by action.
     */
    Page<AuditEvent> findByActionOrderByOccurredAtDesc(
            String action,
            Pageable pageable
    );

    /**

     Find events associated with a specific entity.
     */
    List<AuditEvent> findByEntityTypeAndEntityIdOrderByOccurredAtDesc(
            String entityType,
            String entityId
    );

    /**

     Find events by entity type.
     */
    Page<AuditEvent> findByEntityTypeOrderByOccurredAtDesc(
            String entityType,
            Pageable pageable
    );

    /**

     Find audit events within a specified time range.
     */
    Page<AuditEvent> findByOccurredAtBetweenOrderByOccurredAtDesc(
            OffsetDateTime startDate,
            OffsetDateTime endDate,
            Pageable pageable
    );

    /**

     Find events performed by a specific user

     within a specified time range.
     */
    Page<AuditEvent> findByUser_IdAndOccurredAtBetweenOrderByOccurredAtDesc(
            UUID userId,
            OffsetDateTime startDate,
            OffsetDateTime endDate,
            Pageable pageable
    );

    /**

     Count audit events associated with a specific user.
     */
    long countByUser_Id(UUID userId);

    /**

     Count audit events by action.
     */
    long countByAction(String action);

    /**

     Count events associated with a specific entity.
     */
    long countByEntityTypeAndEntityId(
            String entityType,
            String entityId
    );

    /**

     Retrieve all audit events, newest first.
     */
    Page<AuditEvent> findAllByOrderByOccurredAtDesc(
            Pageable pageable
    );
}