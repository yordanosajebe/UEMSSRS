package edu.university.uemssrs.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "case_categories",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_case_categories_name",
                        columnNames = "name"
                )
        },
        indexes = {
                @Index(name = "idx_case_categories_name", columnList = "name"),
                @Index(name = "idx_case_categories_active", columnList = "active")
        }
)
public class CaseCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Category name
    @NotBlank(message = "Category name is required.")
    @Size(max = 100, message = "Category name must not exceed 100 characters.")
    @Column(nullable = false, length = 100)
    private String name;

    // Description of the category
    @Size(max = 1000, message = "Description must not exceed 1000 characters.")
    @Column(length = 1000)
    private String description;

    // Determines whether this category is available for new reports
    @Column(nullable = false)
    private boolean active = true;

    // Category creation timestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    // Last modification timestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    // Required by JPA
    public CaseCategory() {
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
    }

    // Update modification timestamp before updating
    @PreUpdate
    protected void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }

    // Activate category
    public void activate() {
        this.active = true;
    }

    // Deactivate category without deleting historical records
    public void deactivate() {
        this.active = false;
    }

    // Getters and setters

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }
}