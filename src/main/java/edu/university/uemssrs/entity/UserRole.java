package edu.university.uemssrs.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "user_roles")
public class UserRole {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // User receiving the role
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // Role being assigned
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    // User who granted the role
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assigned_by_id", nullable = false)
    private User assignedBy;

    // Date and time the role was granted
    @Column(nullable = false, updatable = false)
    private OffsetDateTime assignedAt;

    // Current assignment status
    @Column(nullable = false)
    private boolean active = true;

    // Optional explanation for granting the role
    @Column(length = 500)
    private String assignmentReason;

    // User who revoked the role
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "revoked_by_id")
    private User revokedBy;

    // Date and time the role was revoked
    private OffsetDateTime revokedAt;

    // Explanation for revoking the role
    @Column(length = 500)
    private String revocationReason;

    public UserRole() {
    }

    @PrePersist
    protected void onCreate() {
        if (assignedAt == null) {
            assignedAt = OffsetDateTime.now();
        }
    }

    // Revoke a role assignment
    public void revoke(User revokedBy, String reason) {

        if (!active) {
            throw new IllegalStateException(
                    "This role assignment has already been revoked."
            );
        }

        this.active = false;
        this.revokedBy = revokedBy;
        this.revokedAt = OffsetDateTime.now();
        this.revocationReason = reason;
    }

    public UUID getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public User getAssignedBy() {
        return assignedBy;
    }

    public void setAssignedBy(User assignedBy) {
        this.assignedBy = assignedBy;
    }

    public OffsetDateTime getAssignedAt() {
        return assignedAt;
    }

    public boolean isActive() {
        return active;
    }

    public String getAssignmentReason() {
        return assignmentReason;
    }

    public void setAssignmentReason(String assignmentReason) {
        this.assignmentReason = assignmentReason;
    }

    public User getRevokedBy() {
        return revokedBy;
    }

    public OffsetDateTime getRevokedAt() {
        return revokedAt;
    }

    public String getRevocationReason() {
        return revocationReason;
    }
}