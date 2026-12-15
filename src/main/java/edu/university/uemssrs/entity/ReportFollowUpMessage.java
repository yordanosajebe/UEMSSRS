package edu.university.uemssrs.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Confidential two-way follow-up message associated with a report's tracking channel.
 */
@Entity
@Table(
        name = "report_follow_up_messages",
        indexes = {
                @Index(name = "idx_rfm_report", columnList = "report_id"),
                @Index(name = "idx_rfm_created_at", columnList = "created_at")
        }
)
public class ReportFollowUpMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "report_id", nullable = false)
    private Report report;

    @NotBlank
    @Size(max = 100)
    @Column(name = "sender_label", nullable = false, length = 100)
    private String senderLabel;

    @Column(name = "from_officer", nullable = false)
    private boolean fromOfficer;

    @NotBlank
    @Size(max = 3000)
    @Column(nullable = false, length = 3000)
    private String message;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    public ReportFollowUpMessage() {
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = OffsetDateTime.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public Report getReport() {
        return report;
    }

    public void setReport(Report report) {
        this.report = report;
    }

    public String getSenderLabel() {
        return senderLabel;
    }

    public void setSenderLabel(String senderLabel) {
        this.senderLabel = senderLabel;
    }

    public boolean isFromOfficer() {
        return fromOfficer;
    }

    public void setFromOfficer(boolean fromOfficer) {
        this.fromOfficer = fromOfficer;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
