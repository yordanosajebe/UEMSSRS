package edu.university.uemssrs.dto.response;

import edu.university.uemssrs.entity.CaseStatus;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

public class CaseResponse {

    private UUID id;
    private String caseReference;
    private String title;
    private String summary;
    private CaseStatus status;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    private UUID assignedOfficerId;
    private String assignedOfficerName;
    private String assignedUsername;
    private String categoryName;
    private String priority;
    private String location;
    private boolean anonymous;
    private UUID linkedReportId;
    private String linkedReportReference;
    private UUID reporterId;
    private Map<String, String> reporter;

    public CaseResponse() {
    }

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

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(OffsetDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public UUID getAssignedOfficerId() {
        return assignedOfficerId;
    }

    public void setAssignedOfficerId(UUID assignedOfficerId) {
        this.assignedOfficerId = assignedOfficerId;
    }

    public String getAssignedOfficerName() {
        return assignedOfficerName;
    }

    public void setAssignedOfficerName(String assignedOfficerName) {
        this.assignedOfficerName = assignedOfficerName;
    }

    public String getAssignedUsername() {
        return assignedUsername;
    }

    public void setAssignedUsername(String assignedUsername) {
        this.assignedUsername = assignedUsername;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public boolean isAnonymous() {
        return anonymous;
    }

    public void setAnonymous(boolean anonymous) {
        this.anonymous = anonymous;
    }

    public UUID getLinkedReportId() {
        return linkedReportId;
    }

    public void setLinkedReportId(UUID linkedReportId) {
        this.linkedReportId = linkedReportId;
    }

    public String getLinkedReportReference() {
        return linkedReportReference;
    }

    public void setLinkedReportReference(String linkedReportReference) {
        this.linkedReportReference = linkedReportReference;
    }

    public UUID getReporterId() {
        return reporterId;
    }

    public void setReporterId(UUID reporterId) {
        this.reporterId = reporterId;
    }

    public Map<String, String> getReporter() {
        return reporter;
    }

    public void setReporter(Map<String, String> reporter) {
        this.reporter = reporter;
    }
}