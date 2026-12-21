package edu.university.uemssrs.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "reports",
        indexes = {
                @Index(name = "idx_reports_status", columnList = "status"),
                @Index(name = "idx_reports_category", columnList = "category_id"),
                @Index(name = "idx_reports_reporter", columnList = "reporter_id"),
                @Index(name = "idx_reports_submitted_at", columnList = "submitted_at"),
                @Index(name = "idx_reports_case_reference", columnList = "case_reference"),
                @Index(name = "idx_reports_reporter_email", columnList = "reporter_email")
        }
)
public class Report {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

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

    @Column(name = "case_reference", length = 50)
    private String caseReference;

    @Column(length = 20)
    private String priority = "Medium";

    @Column(name = "incident_date")
    private LocalDate incidentDate;

    @Column(length = 255)
    private String location;

    @Column(name = "reporter_name", length = 150)
    private String reporterName;

    @Column(name = "reporter_email", length = 150)
    private String reporterEmail;

    @Column(name = "reporter_phone", length = 50)
    private String reporterPhone;

    @Column(name = "reporter_affiliation", length = 80)
    private String reporterAffiliation;

    @Column(name = "tracking_secret_hash", length = 255)
    private String trackingSecretHash;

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
    }

    // Getters and setters

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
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

    public String getCaseReference() {
        return caseReference;
    }

    public void setCaseReference(String caseReference) {
        this.caseReference = caseReference;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public LocalDate getIncidentDate() {
        return incidentDate;
    }

    public void setIncidentDate(LocalDate incidentDate) {
        this.incidentDate = incidentDate;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getReporterName() {
        return reporterName;
    }

    public void setReporterName(String reporterName) {
        this.reporterName = reporterName;
    }

    public String getReporterEmail() {
        return reporterEmail;
    }

    public void setReporterEmail(String reporterEmail) {
        this.reporterEmail = reporterEmail;
    }

    public String getReporterPhone() {
        return reporterPhone;
    }

    public void setReporterPhone(String reporterPhone) {
        this.reporterPhone = reporterPhone;
    }

    public String getReporterAffiliation() {
        return reporterAffiliation;
    }

    public void setReporterAffiliation(String reporterAffiliation) {
        this.reporterAffiliation = reporterAffiliation;
    }

    public String getTrackingSecretHash() {
        return trackingSecretHash;
    }

    public void setTrackingSecretHash(String trackingSecretHash) {
        this.trackingSecretHash = trackingSecretHash;
    }
}