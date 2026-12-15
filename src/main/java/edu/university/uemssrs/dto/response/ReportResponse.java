package edu.university.uemssrs.dto.response;

import edu.university.uemssrs.entity.ReportStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public class ReportResponse {

    private UUID id;
    private String reportReference;
    private String title;
    private String description;
    private boolean anonymous;
    private ReportStatus status;
    private UUID categoryId;
    private String categoryName;
    private OffsetDateTime submittedAt;
    private UUID reporterId;
    private String reporterUsername;
    private String reporterName;
    private String trackingCode;
    private String priority;
    private String incidentDate;
    private String location;
    private String contactName;
    private String contactEmail;
    private String contactPhone;
    private String contactAffiliation;
    private String linkedCaseReference;
    private String linkedCaseStatus;

    public ReportResponse() {
    }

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

    public UUID getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(UUID categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public OffsetDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(OffsetDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }

    public UUID getReporterId() {
        return reporterId;
    }

    public void setReporterId(UUID reporterId) {
        this.reporterId = reporterId;
    }

    public String getReporterUsername() {
        return reporterUsername;
    }

    public void setReporterUsername(String reporterUsername) {
        this.reporterUsername = reporterUsername;
    }

    public String getReporterName() {
        return reporterName;
    }

    public void setReporterName(String reporterName) {
        this.reporterName = reporterName;
    }

    public String getTrackingCode() {
        return trackingCode;
    }

    public void setTrackingCode(String trackingCode) {
        this.trackingCode = trackingCode;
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

    public String getLinkedCaseReference() {
        return linkedCaseReference;
    }

    public void setLinkedCaseReference(String linkedCaseReference) {
        this.linkedCaseReference = linkedCaseReference;
    }

    public String getLinkedCaseStatus() {
        return linkedCaseStatus;
    }

    public void setLinkedCaseStatus(String linkedCaseStatus) {
        this.linkedCaseStatus = linkedCaseStatus;
    }
}