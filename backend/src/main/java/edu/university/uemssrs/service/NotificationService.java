package edu.university.uemssrs.service;

import edu.university.uemssrs.dto.mapper.NotificationMapper;
import edu.university.uemssrs.dto.response.NotificationResponse;
import edu.university.uemssrs.entity.Notification;
import edu.university.uemssrs.entity.NotificationType;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.exception.ResourceNotFoundException;
import edu.university.uemssrs.repository.NotificationRepository;
import edu.university.uemssrs.repository.UserRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final NotificationMapper notificationMapper;

    public NotificationService(
            NotificationRepository notificationRepository,
            UserRepository userRepository,
            NotificationMapper notificationMapper
    ) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.notificationMapper = notificationMapper;
    }

    // Create a notification for a specific user.
    public Notification createNotification(
            UUID recipientId,
            String title,
            String message,
            NotificationType type
    ) {
        validateRecipientId(recipientId);
        validateTitle(title);
        validateMessage(message);
        validateNotificationType(type);

        User recipient = userRepository.findById(recipientId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Notification recipient not found: "
                                        + recipientId
                        )
                );

        Notification notification = new Notification();

        notification.setRecipient(recipient);
        notification.setTitle(title.trim());
        notification.setMessage(message.trim());
        notification.setType(type);

        // The entity automatically initializes read, archived,
        // createdAt, and related lifecycle fields.

        return notificationRepository.save(notification);
    }

    // Find a notification by ID.
    @Transactional(readOnly = true)
    public Notification findById(UUID notificationId) {
        if (notificationId == null) {
            throw new IllegalArgumentException(
                    "Notification ID is required."
            );
        }

        return notificationRepository.findById(notificationId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Notification not found: " + notificationId
                        )
                );
    }

    // Find a notification belonging to a specific user.
    @Transactional(readOnly = true)
    public Notification findByIdAndRecipient(
            UUID notificationId,
            UUID recipientId
    ) {
        validateNotificationId(notificationId);
        validateRecipientId(recipientId);

        return notificationRepository
                .findByIdAndRecipient_Id(notificationId, recipientId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Notification not found for this user."
                        )
                );
    }

    // Retrieve all notifications belonging to a user.
    @Transactional(readOnly = true)
    public Page<Notification> getNotificationsByRecipient(
            UUID recipientId,
            Pageable pageable
    ) {
        validateRecipientExists(recipientId);

        return notificationRepository
                .findByRecipient_IdOrderByCreatedAtDesc(
                        recipientId,
                        pageable
                );
    }

    // Retrieve unread notifications belonging to a user.
    @Transactional(readOnly = true)
    public Page<Notification> getUnreadNotifications(
            UUID recipientId,
            Pageable pageable
    ) {
        validateRecipientExists(recipientId);

        return notificationRepository
                .findByRecipient_IdAndReadFalseOrderByCreatedAtDesc(
                        recipientId,
                        pageable
                );
    }

    // Retrieve archived notifications belonging to a user.
    @Transactional(readOnly = true)
    public Page<Notification> getArchivedNotifications(
            UUID recipientId,
            Pageable pageable
    ) {
        validateRecipientExists(recipientId);

        return notificationRepository
                .findByRecipient_IdAndArchivedTrueOrderByCreatedAtDesc(
                        recipientId,
                        pageable
                );
    }

    // Retrieve active (non-archived) notifications.
    @Transactional(readOnly = true)
    public Page<Notification> getActiveNotifications(
            UUID recipientId,
            Pageable pageable
    ) {
        validateRecipientExists(recipientId);

        return notificationRepository
                .findByRecipient_IdAndArchivedFalseOrderByCreatedAtDesc(
                        recipientId,
                        pageable
                );
    }

    // Retrieve active (non-archived) notification DTOs.
    @Transactional(readOnly = true)
    public Page<NotificationResponse> getActiveNotificationResponses(
            UUID recipientId,
            Pageable pageable
    ) {
        return getActiveNotifications(recipientId, pageable)
                .map(notificationMapper::toResponse);
    }

    public NotificationResponse markAsReadResponse(
            UUID notificationId,
            UUID recipientId
    ) {
        return notificationMapper.toResponse(
                markAsRead(notificationId, recipientId)
        );
    }

    public NotificationResponse archiveNotificationResponse(
            UUID notificationId,
            UUID recipientId
    ) {
        return notificationMapper.toResponse(
                archiveNotification(notificationId, recipientId)
        );
    }

    // Retrieve notifications by recipient and notification type.
    @Transactional(readOnly = true)
    public List<Notification> getNotificationsByType(
            UUID recipientId,
            NotificationType type
    ) {
        validateRecipientExists(recipientId);
        validateNotificationType(type);

        return notificationRepository
                .findByRecipient_IdAndTypeOrderByCreatedAtDesc(
                        recipientId,
                        type
                );
    }

    // Mark a notification as read.
    public Notification markAsRead(
            UUID notificationId,
            UUID recipientId
    ) {
        Notification notification =
                findByIdAndRecipient(notificationId, recipientId);

        notification.markAsRead();

        return notificationRepository.save(notification);
    }

    // Archive a notification.
    public Notification archiveNotification(
            UUID notificationId,
            UUID recipientId
    ) {
        Notification notification =
                findByIdAndRecipient(notificationId, recipientId);

        notification.archive();

        return notificationRepository.save(notification);
    }

    // Count unread, non-archived notifications for a user.
    @Transactional(readOnly = true)
    public long countUnreadNotifications(UUID recipientId) {
        validateRecipientExists(recipientId);

        return notificationRepository
                .countByRecipient_IdAndReadFalseAndArchivedFalse(
                        recipientId
                );
    }

    // Count all notifications belonging to a user.
    @Transactional(readOnly = true)
    public long countNotificationsByRecipient(UUID recipientId) {
        validateRecipientExists(recipientId);

        return notificationRepository
                .countByRecipient_Id(recipientId);
    }

    // Count notifications by recipient and type.
    @Transactional(readOnly = true)
    public long countNotificationsByType(
            UUID recipientId,
            NotificationType type
    ) {
        validateRecipientExists(recipientId);
        validateNotificationType(type);

        return notificationRepository
                .countByRecipient_IdAndType(recipientId, type);
    }

    // Retrieve all notifications with pagination.
    @Transactional(readOnly = true)
    public Page<Notification> getAllNotifications(Pageable pageable) {
        return notificationRepository
                .findAllByOrderByCreatedAtDesc(pageable);
    }

    // Check whether a notification exists.
    @Transactional(readOnly = true)
    public boolean notificationExists(UUID notificationId) {
        return notificationId != null &&
                notificationRepository.existsById(notificationId);
    }

    // Validate notification ID.
    private void validateNotificationId(UUID notificationId) {
        if (notificationId == null) {
            throw new IllegalArgumentException(
                    "Notification ID is required."
            );
        }
    }

    // Validate recipient ID.
    private void validateRecipientId(UUID recipientId) {
        if (recipientId == null) {
            throw new IllegalArgumentException(
                    "Recipient ID is required."
            );
        }
    }

    // Validate that recipient exists.
    private void validateRecipientExists(UUID recipientId) {
        validateRecipientId(recipientId);

        if (!userRepository.existsById(recipientId)) {
            throw new IllegalArgumentException(
                    "Notification recipient does not exist."
            );
        }
    }

    // Validate notification title.
    private void validateTitle(String title) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "Notification title is required."
            );
        }

        if (title.trim().length() > 200) {
            throw new IllegalArgumentException(
                    "Notification title cannot exceed 200 characters."
            );
        }
    }

    // Validate notification message.
    private void validateMessage(String message) {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException(
                    "Notification message is required."
            );
        }

        if (message.trim().length() > 2000) {
            throw new IllegalArgumentException(
                    "Notification message cannot exceed 2000 characters."
            );
        }
    }

    // Validate notification type.
    private void validateNotificationType(NotificationType type) {
        if (type == null) {
            throw new IllegalArgumentException(
                    "Notification type is required."
            );
        }
    }
}