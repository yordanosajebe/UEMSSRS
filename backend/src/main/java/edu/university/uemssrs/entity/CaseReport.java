package edu.university.uemssrs.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "case_reports",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_case_report_pair",
                        columnNames = {"case_id", "report_id"}
                )
        },
        indexes = {
                @Index(name = "idx_case_reports_case", columnList = "case_id"),
                @Index(name = "idx_case_reports_report", columnList = "report_id"),
                @Index(name = "idx_case_reports_linked_by", columnList = "linked_by_id"),
                @Index(name = "idx_case_reports_linked_at", columnList = "linked_at")
        }
)
public class CaseReport {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Associated safeguarding case
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_id", nullable = false)
    private SafeguardingCase safeguardingCase;

    // Associated report
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "report_id", nullable = false)
    private Report report;

    // User responsible for linking the report
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "linked_by_id", nullable = false)
    private User linkedBy;

    // Date and time the report was linked
    @Column(name = "linked_at", nullable = false, updatable = false)
    private OffsetDateTime linkedAt;

    // Explanation for linking the report to the case
    @NotBlank(message = "A linking reason is required.")
    @Size(max = 1000, message = "Linking reason must not exceed 1000 characters.")
    @Column(name = "linking_reason", nullable = false, length = 1000)
    private String linkingReason;

    // JPA requires a no-argument constructor
    public CaseReport() {
    }

    // Automatically initialize the linking timestamp
    @PrePersist
    protected void onCreate() {
        if (this.linkedAt == null) {
            this.linkedAt = OffsetDateTime.now();
        }
    }

    // Getters and setters

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public SafeguardingCase getSafeguardingCase() {
        return safeguardingCase;
    }

    public void setSafeguardingCase(SafeguardingCase safeguardingCase) {
        this.safeguardingCase = safeguardingCase;
    }

    public Report getReport() {
        return report;
    }

    public void setReport(Report report) {
        this.report = report;
    }

    public User getLinkedBy() {
        return linkedBy;
    }

    public void setLinkedBy(User linkedBy) {
        this.linkedBy = linkedBy;
    }

    public OffsetDateTime getLinkedAt() {
        return linkedAt;
    }

    public String getLinkingReason() {
        return linkingReason;
    }

    public void setLinkingReason(String linkingReason) {
        this.linkingReason = linkingReason;
    }
}