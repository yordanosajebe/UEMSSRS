package edu.university.uemssrs.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "investigation_activities",
        indexes = {
                @Index(name = "idx_activity_case", columnList = "case_id"),
                @Index(name = "idx_activity_user", columnList = "performed_by_id"),
                @Index(name = "idx_activity_date", columnList = "activity_date")
        }
)
public class InvestigationActivity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Safeguarding case associated with the activity
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_id", nullable = false)
    private SafeguardingCase safeguardingCase;

    // User who performed the activity
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "performed_by_id", nullable = false)
    private User performedBy;

    // Type of investigation activity
    @Enumerated(EnumType.STRING)
    @Column(name = "activity_type", nullable = false, length = 50)
    private InvestigationActivityType activityType;

    // Description of the activity
    @Column(nullable = false, length = 3000)
    private String description;

    // Date and time when the activity occurred
    @Column(name = "activity_date", nullable = false)
    private OffsetDateTime activityDate;

    // Outcome or result of the activity
    @Column(name = "outcome_notes", length = 3000)
    private String outcomeNotes;

    // Date and time when the activity record was created
    @Column(name = "recorded_at", nullable = false, updatable = false)
    private OffsetDateTime recordedAt;

    public InvestigationActivity() {
    }

    // Automatically set record creation time
    @PrePersist
    protected void onCreate() {
        if (recordedAt == null) {
            recordedAt = OffsetDateTime.now();
        }

        if (activityDate == null) {
            activityDate = OffsetDateTime.now();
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

    public User getPerformedBy() {
        return performedBy;
    }

    public void setPerformedBy(User performedBy) {
        this.performedBy = performedBy;
    }

    public InvestigationActivityType getActivityType() {
        return activityType;
    }

    public void setActivityType(InvestigationActivityType activityType) {
        this.activityType = activityType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public OffsetDateTime getActivityDate() {
        return activityDate;
    }

    public void setActivityDate(OffsetDateTime activityDate) {
        this.activityDate = activityDate;
    }

    public String getOutcomeNotes() {
        return outcomeNotes;
    }

    public void setOutcomeNotes(String outcomeNotes) {
        this.outcomeNotes = outcomeNotes;
    }

    public OffsetDateTime getRecordedAt() {
        return recordedAt;
    }
}