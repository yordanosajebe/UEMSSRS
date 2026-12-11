package edu.university.uemssrs.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "decisions",
        indexes = {
                @Index(name = "idx_decision_case", columnList = "case_id"),
                @Index(name = "idx_decision_maker", columnList = "decided_by_id"),
                @Index(name = "idx_decision_date", columnList = "decided_at")
        }
)
public class Decision {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Safeguarding case associated with the decision
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_id", nullable = false)
    private SafeguardingCase safeguardingCase;

    // Authorized user who made the decision
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "decided_by_id", nullable = false)
    private User decidedBy;

    // Type of decision
    @Enumerated(EnumType.STRING)
    @Column(name = "decision_type", nullable = false, length = 50)
    private DecisionType decisionType;

    // Explanation supporting the decision
    @Column(nullable = false, length = 5000)
    private String rationale;

    // Unique reference number for the decision
    @Column(name = "decision_reference", unique = true, length = 100)
    private String decisionReference;

    // Date and time when the decision was made
    @Column(name = "decided_at", nullable = false, updatable = false)
    private OffsetDateTime decidedAt;

    // Date and time when the decision was recorded
    @Column(name = "recorded_at", nullable = false, updatable = false)
    private OffsetDateTime recordedAt;

    // Additional administrative notes
    @Column(name = "administrative_notes", length = 2000)
    private String administrativeNotes;

    public Decision() {
    }

    // Automatically record timestamps
    @PrePersist
    protected void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();

        if (decidedAt == null) {
            decidedAt = now;
        }

        if (recordedAt == null) {
            recordedAt = now;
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

    public User getDecidedBy() {
        return decidedBy;
    }

    public void setDecidedBy(User decidedBy) {
        this.decidedBy = decidedBy;
    }

    public DecisionType getDecisionType() {
        return decisionType;
    }

    public void setDecisionType(DecisionType decisionType) {
        this.decisionType = decisionType;
    }

    public String getRationale() {
        return rationale;
    }

    public void setRationale(String rationale) {
        this.rationale = rationale;
    }

    public String getDecisionReference() {
        return decisionReference;
    }

    public void setDecisionReference(String decisionReference) {
        this.decisionReference = decisionReference;
    }

    public OffsetDateTime getDecidedAt() {
        return decidedAt;
    }

    public OffsetDateTime getRecordedAt() {
        return recordedAt;
    }

    public String getAdministrativeNotes() {
        return administrativeNotes;
    }

    public void setAdministrativeNotes(String administrativeNotes) {
        this.administrativeNotes = administrativeNotes;
    }
}