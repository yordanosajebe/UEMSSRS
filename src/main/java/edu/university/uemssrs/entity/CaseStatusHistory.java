package edu.university.uemssrs.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "case_status_history")
public class CaseStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // The safeguarding case whose status changed
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_id", nullable = false)
    private SafeguardingCase safeguardingCase;

    // Previous status of the case
    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", length = 50)
    private CaseStatus previousStatus;

    // New status of the case
    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", nullable = false, length = 50)
    private CaseStatus newStatus;

    // User who changed the status
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "changed_by_id", nullable = false)
    private User changedBy;

    // Explanation for the status change
    @Column(name = "change_reason", nullable = false, length = 1000)
    private String changeReason;

    // Date and time of the status change
    @Column(nullable = false, updatable = false)
    private OffsetDateTime changedAt;

    public CaseStatusHistory() {
    }

    // Automatically record the creation time
    @PrePersist
    protected void onCreate() {
        if (changedAt == null) {
            changedAt = OffsetDateTime.now();
        }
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

    public CaseStatus getPreviousStatus() {
        return previousStatus;
    }

    public void setPreviousStatus(CaseStatus previousStatus) {
        this.previousStatus = previousStatus;
    }

    public CaseStatus getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(CaseStatus newStatus) {
        this.newStatus = newStatus;
    }

    public User getChangedBy() {
        return changedBy;
    }

    public void setChangedBy(User changedBy) {
        this.changedBy = changedBy;
    }

    public String getChangeReason() {
        return changeReason;
    }

    public void setChangeReason(String changeReason) {
        this.changeReason = changeReason;
    }

    public OffsetDateTime getChangedAt() {
        return changedAt;
    }
}