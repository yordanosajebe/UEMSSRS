package edu.university.uemssrs.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "notifications",
        indexes = {
                @Index(name = "idx_notification_recipient", columnList = "recipient_id"),
                @Index(name = "idx_notification_created", columnList = "created_at"),
                @Index(name = "idx_notification_status", columnList = "read")
        }
)
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // User who receives the notification
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_id", nullable = false)
    private User recipient;

    // Notification title
    @Column(nullable = false, length = 200)
    private String title;

    // Notification message
    @Column(nullable = false, length = 2000)
    private String message;

    // Notification category
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private NotificationType type;

    // Indicates whether the notification has been read
    @Column(nullable = false)
    private boolean read = false;

    // Date and time when the notification was created
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    // Date and time when the notification was read
    private OffsetDateTime readAt;

    // Indicates whether the notification is archived
    @Column(nullable = false)
    private boolean archived = false;

    // Date and time when the notification was archived
    private OffsetDateTime archivedAt;

    public Notification() {
    }

    // Automatically set notification creation time
    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = OffsetDateTime.now();
        }
    }

    // Mark notification as read
    public void markAsRead() {

        if (archived) {
            throw new IllegalStateException(
                    "An archived notification cannot be marked as read."
            );
        }

        if (!read) {
            this.read = true;
            this.readAt = OffsetDateTime.now();
        }
    }

    // Archive notification
    public void archive() {

        if (!archived) {
            this.archived = true;
            this.archivedAt = OffsetDateTime.now();
        }
    }

    // Getters and setters

    public UUID getId() {
        return id;
    }

    public User getRecipient() {
        return recipient;
    }

    public void setRecipient(User recipient) {
        this.recipient = recipient;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public NotificationType getType() {
        return type;
    }

    public void setType(NotificationType type) {
        this.type = type;
    }

    public boolean isRead() {
        return read;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getReadAt() {
        return readAt;
    }

    public boolean isArchived() {
        return archived;
    }

    public OffsetDateTime getArchivedAt() {
        return archivedAt;
    }
}