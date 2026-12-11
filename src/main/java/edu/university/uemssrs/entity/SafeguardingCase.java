package edu.university.uemssrs.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "cases",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_cases_case_reference",
                        columnNames = "case_reference"
                )
        },
        indexes = {
                @Index(name = "idx_cases_status", columnList = "status"),
                @Index(name = "idx_cases_created_at", columnList = "created_at"),
                @Index(name = "idx_cases_case_reference", columnList = "case_reference")
        }
)
public class SafeguardingCase {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Unique reference assigned to each safeguarding case
    @NotBlank(message = "Case reference is required.")
    @Size(max = 50, message = "Case reference must not exceed 50 characters.")
    @Column(
            name = "case_reference",
            nullable = false,
            unique = true,
            updatable = false,
            length = 50
    )
    private String caseReference;

    // Case title
    @NotBlank(message = "Case title is required.")
    @Size(max = 200, message = "Case title must not exceed 200 characters.")
    @Column(nullable = false, length = 200)
    private String title;

    // General summary of the case
    @Size(max = 5000, message = "Case summary must not exceed 5000 characters.")
    @Column(length = 5000)
    private String summary;

    // Current case processing status
    @NotNull(message = "Case status is required.")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private CaseStatus status = CaseStatus.OPEN;

    // Case creation timestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    // Last modification timestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    // Required by JPA
    public SafeguardingCase() {
    }

    // Initialize timestamps before inserting
    @PrePersist
    protected void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();

        if (createdAt == null) {
            createdAt = now;
        }

        if (updatedAt == null) {
            updatedAt = now;
        }

        if (status == null) {
            status = CaseStatus.OPEN;
        }
    }

    // Update modification timestamp before updating
    @PreUpdate
    protected void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }

    // Getters and setters

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getCaseReference() {
        return caseReference;
    }

    public void setCaseReference(String caseReference) {
        this.caseReference = caseReference;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public CaseStatus getStatus() {
        return status;
    }

    public void setStatus(CaseStatus status) {
        this.status = status;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }
}