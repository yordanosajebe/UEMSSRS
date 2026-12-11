package edu.university.uemssrs.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "case_assignments",
        indexes = {
                @Index(name = "idx_case_assignments_case", columnList = "case_id"),
                @Index(name = "idx_case_assignments_user", columnList = "assigned_user_id"),
                @Index(name = "idx_case_assignments_role", columnList = "role_id"),
                @Index(name = "idx_case_assignments_active", columnList = "active"),
                @Index(name = "idx_case_assignments_assigned_at", columnList = "assigned_at")
        }
)
public class CaseAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Safeguarding case being assigned
    @NotNull(message = "Safeguarding case is required.")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_id", nullable = false)
    private SafeguardingCase safeguardingCase;

    // Staff member receiving the assignment
    @NotNull(message = "Assigned user is required.")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assigned_user_id", nullable = false)
    private User assignedUser;

    // User who created the assignment
    @NotNull(message = "Assigning user is required.")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assigned_by_id", nullable = false)
    private User assignedBy;

    // Role under which the staff member handles the case
    @NotNull(message = "Assignment role is required.")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    // Assignment creation timestamp
    @Column(name = "assigned_at", nullable = false, updatable = false)
    private OffsetDateTime assignedAt;

    // Additional assignment information
    @Size(max = 1000, message = "Assignment notes must not exceed 1000 characters.")
    @Column(name = "assignment_notes", length = 1000)
    private String assignmentNotes;

    // Indicates whether the assignment is currently active
    @Column(nullable = false)
    private boolean active = true;

    // Timestamp when the assignment ended
    @Column(name = "ended_at")
    private OffsetDateTime endedAt;

    // User who ended the assignment
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ended_by_id")
    private User endedBy;

    // Explanation for ending the assignment
    @Size(max = 1000, message = "End reason must not exceed 1000 characters.")
    @Column(name = "end_reason", length = 1000)
    private String endReason;

    // Required by JPA
    public CaseAssignment() {
    }

    // Automatically initialize assignment information
    @PrePersist
    protected void onCreate() {
        if (assignedAt == null) {
            assignedAt = OffsetDateTime.now();
        }
    }

    // End an active assignment while preserving its history
    public void endAssignment(User endedBy, String reason) {

        if (!this.active) {
            throw new IllegalStateException(
                    "This assignment has already ended."
            );
        }

        if (endedBy == null) {
            throw new IllegalArgumentException(
                    "The user ending the assignment is required."
            );
        }

        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException(
                    "A reason for ending the assignment is required."
            );
        }

        if (reason.trim().length() > 1000) {
            throw new IllegalArgumentException(
                    "The end reason must not exceed 1000 characters."
            );
        }

        this.active = false;
        this.endedBy = endedBy;
        this.endReason = reason.trim();
        this.endedAt = OffsetDateTime.now();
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

    public User getAssignedUser() {
        return assignedUser;
    }

    public void setAssignedUser(User assignedUser) {
        this.assignedUser = assignedUser;
    }

    public User getAssignedBy() {
        return assignedBy;
    }

    public void setAssignedBy(User assignedBy) {
        this.assignedBy = assignedBy;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public OffsetDateTime getAssignedAt() {
        return assignedAt;
    }

    public String getAssignmentNotes() {
        return assignmentNotes;
    }

    public void setAssignmentNotes(String assignmentNotes) {
        this.assignmentNotes = assignmentNotes;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public OffsetDateTime getEndedAt() {
        return endedAt;
    }

    public User getEndedBy() {
        return endedBy;
    }

    public String getEndReason() {
        return endReason;
    }
}