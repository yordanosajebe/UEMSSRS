package edu.university.uemssrs.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "reports",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_reports_report_reference",
                        columnNames = "report_reference"
                )
        },
        indexes = {
                @Index(name = "idx_reports_status", columnList = "status"),
                @Index(name = "idx_reports_category", columnList = "category_id"),
                @Index(name = "idx_reports_reporter", columnList = "reporter_id"),
                @Index(name = "idx_reports_submitted_at", columnList = "submitted_at"),
                @Index(name = "idx_reports_reference", columnList = "report_reference")
        }
)
public class Report {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Human-readable unique reference for report tracking and case linkage
    @Size(max = 50, message = "Report reference must not exceed 50 characters.")
    @Column(name = "report_reference", unique = true, updatable = false, length = 50)
    private String reportReference;

    // SHA-256 hash of one-time anonymous tracking secret (never exposed in responses)
    @Column(name = "tracking_token_hash", length = 128)
    private String trackingTokenHash;

    // Report title
    @NotBlank(message = "Report title is required.")
    @Size(max = 200, message = "Title must not exceed 200 characters.")
    @Column(nullable = false, length = 200)
    private String title;

    // Detailed report description
    @NotBlank(message = "Report description is required.")
    @Size(max = 5000, message = "Description must not exceed 5000 characters.")
    @Column(nullable = false, length = 5000)
    private String description;

    // Indicates whether the report was submitted anonymously
    @Column(nullable = false)
    private boolean anonymous = false;

    // Current report processing status
    @NotNull(message = "Report status is required.")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private ReportStatus status = ReportStatus.SUBMITTED;

    // Reporter may be null when the report is anonymous
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reporter_id")
    private User reporter;

    // Category associated with the report
    @NotNull(message = "Report category is required.")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private CaseCategory category;

    // Report submission timestamp
    @Column(name = "submitted_at", nullable = false, updatable = false)
    private OffsetDateTime submittedAt;

    @Size(max = 20)
    @Column(length = 20)
    private String priority = "Medium";

    @Size(max = 30)
    @Column(name = "incident_date", length = 30)
    private String incidentDate;

    @Size(max = 255)
    @Column(length = 255)
    private String location;

    @Size(max = 150)
    @Column(name = "contact_name", length = 150)
    private String contactName;

    @Size(max = 150)
    @Column(name = "contact_email", length = 150)
    private String contactEmail;

    @Size(max = 50)
    @Column(name = "contact_phone", length = 50)
    private String contactPhone;

    @Size(max = 100)
    @Column(name = "contact_affiliation", length = 100)
    private String contactAffiliation;

    // Required by JPA
    public Report() {
    }

    // Automatically initialize submission information
    @PrePersist
    protected void onCreate() {

        if (submittedAt == null) {
            submittedAt = OffsetDateTime.now();
        }

        if (status == null) {
            status = ReportStatus.SUBMITTED;
        }

        if (reportReference == null || reportReference.isBlank()) {
            reportReference = "BDU-RPT-" + UUID.randomUUID().toString()
                    .replace("-", "")
                    .substring(0, 10)
                    .toUpperCase();
        }
    }

    // Getters and setters

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getReportReference() {
        return reportReference;
    }

    public void setReportReference(String reportReference) {
        this.reportReference = reportReference;
    }

    public String getTrackingTokenHash() {
        return trackingTokenHash;
    }

    public void setTrackingTokenHash(String trackingTokenHash) {
        this.trackingTokenHash = trackingTokenHash;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isAnonymous() {
        return anonymous;
    }

    public void setAnonymous(boolean anonymous) {
        this.anonymous = anonymous;
    }

    public ReportStatus getStatus() {
        return status;
    }

    public void setStatus(ReportStatus status) {
        this.status = status;
    }

    public User getReporter() {
        return reporter;
    }

    public void setReporter(User reporter) {
        this.reporter = reporter;
    }

    public CaseCategory getCategory() {
        return category;
    }

    public void setCategory(CaseCategory category) {
        this.category = category;
    }

    public OffsetDateTime getSubmittedAt() {
        return submittedAt;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public String getIncidentDate() {
        return incidentDate;
    }

    public void setIncidentDate(String incidentDate) {
        this.incidentDate = incidentDate;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getContactName() {
        return contactName;
    }

    public void setContactName(String contactName) {
        this.contactName = contactName;
    }

    public String getContactEmail() {
        return contactEmail;
    }

    public void setContactEmail(String contactEmail) {
        this.contactEmail = contactEmail;
    }

    public String getContactPhone() {
        return contactPhone;
    }

    public void setContactPhone(String contactPhone) {
        this.contactPhone = contactPhone;
    }

    public String getContactAffiliation() {
        return contactAffiliation;
    }

    public void setContactAffiliation(String contactAffiliation) {
        this.contactAffiliation = contactAffiliation;
    }
}