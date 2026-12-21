package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.Notification;
import edu.university.uemssrs.entity.NotificationType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface NotificationRepository
        extends JpaRepository<Notification, UUID> {

    // Find all notifications belonging to a specific user.
    Page<Notification> findByRecipient_IdOrderByCreatedAtDesc(
            UUID recipientId,
            Pageable pageable
    );

    // Find unread notifications belonging to a user.
    Page<Notification> findByRecipient_IdAndReadFalseOrderByCreatedAtDesc(
            UUID recipientId,
            Pageable pageable
    );

    // Find archived notifications belonging to a user.
    Page<Notification> findByRecipient_IdAndArchivedTrueOrderByCreatedAtDesc(
            UUID recipientId,
            Pageable pageable
    );

    // Find active (non-archived) notifications belonging to a user.
    Page<Notification> findByRecipient_IdAndArchivedFalseOrderByCreatedAtDesc(
            UUID recipientId,
            Pageable pageable
    );

    // Find notifications by recipient and notification type.
    List<Notification> findByRecipient_IdAndTypeOrderByCreatedAtDesc(
            UUID recipientId,
            NotificationType type
    );

    // Find a specific notification belonging to a specific user.
    Optional<Notification> findByIdAndRecipient_Id(
            UUID notificationId,
            UUID recipientId
    );

    // Count unread notifications belonging to a user.
    long countByRecipient_IdAndReadFalseAndArchivedFalse(
            UUID recipientId
    );

    // Count all notifications belonging to a user.
    long countByRecipient_Id(UUID recipientId);

    // Count notifications by type for a specific user.
    long countByRecipient_IdAndType(
            UUID recipientId,
            NotificationType type
    );

    // Retrieve all notifications, newest first.
    Page<Notification> findAllByOrderByCreatedAtDesc(
            Pageable pageable
    );
}