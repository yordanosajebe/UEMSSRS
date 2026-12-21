package edu.university.uemssrs.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "communications",
        indexes = {
                @Index(name = "idx_communication_case", columnList = "case_id"),
                @Index(name = "idx_communication_sender", columnList = "sender_id"),
                @Index(name = "idx_communication_recipient", columnList = "recipient_id")
        }
)
public class Communication {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Safeguarding case associated with this message
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_id", nullable = false)
    private SafeguardingCase safeguardingCase;

    // User who sent the message
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sender_id", nullable = false)
    private User sender;

    // User receiving the message (optional)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recipient_id")
    private User recipient;

    // Message content
    @Column(nullable = false, length = 5000)
    private String message;

    // Indicates whether the message contains confidential information
    @Column(nullable = false)
    private boolean confidential = false;

    // Current message status
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CommunicationStatus status = CommunicationStatus.SENT;

    // Date and time when the message was sent
    @Column(name = "sent_at", nullable = false, updatable = false)
    private OffsetDateTime sentAt;

    // Date and time when the message was read
    private OffsetDateTime readAt;

    public Communication() {
    }

    // Automatically set message creation time
    @PrePersist
    protected void onCreate() {
        if (sentAt == null) {
            sentAt = OffsetDateTime.now();
        }
    }

    // Mark a message as read
    public void markAsRead() {

        if (status == CommunicationStatus.ARCHIVED) {
            throw new IllegalStateException(
                    "An archived message cannot be marked as read."
            );
        }

        if (status == CommunicationStatus.SENT) {
            this.status = CommunicationStatus.READ;
            this.readAt = OffsetDateTime.now();
        }
    }

    // Archive a message
    public void archive() {
        this.status = CommunicationStatus.ARCHIVED;
    }

    // Getters and setters

    public UUID getId() {
        return id;
    }

    public SafeguardingCase getSafeguardingCase() {
        return safeguardingCase;
    }

    public void setSafeguardingCase(SafeguardingCase safeguardingCase) {
        this.safeguardingCase = safeguardingCase;
    }

    public User getSender() {
        return sender;
    }

    public void setSender(User sender) {
        this.sender = sender;
    }

    public User getRecipient() {
        return recipient;
    }

    public void setRecipient(User recipient) {
        this.recipient = recipient;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public boolean isConfidential() {
        return confidential;
    }

    public void setConfidential(boolean confidential) {
        this.confidential = confidential;
    }

    public CommunicationStatus getStatus() {
        return status;
    }

    public OffsetDateTime getSentAt() {
        return sentAt;
    }

    public OffsetDateTime getReadAt() {
        return readAt;
    }
}