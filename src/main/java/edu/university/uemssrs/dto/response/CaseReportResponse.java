package edu.university.uemssrs.dto.response;

import java.time.OffsetDateTime;
import java.util.UUID;

public class CaseReportResponse {

    private UUID id;
    private UUID caseId;
    private UUID reportId;
    private UUID linkedById;
    private String linkedByUsername;
    private OffsetDateTime linkedAt;
    private String linkingReason;

    public CaseReportResponse() {
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getCaseId() {
        return caseId;
    }

    public void setCaseId(UUID caseId) {
        this.caseId = caseId;
    }

    public UUID getReportId() {
        return reportId;
    }

    public void setReportId(UUID reportId) {
        this.reportId = reportId;
    }

    public UUID getLinkedById() {
        return linkedById;
    }

    public void setLinkedById(UUID linkedById) {
        this.linkedById = linkedById;
    }

    public String getLinkedByUsername() {
        return linkedByUsername;
    }

    public void setLinkedByUsername(String linkedByUsername) {
        this.linkedByUsername = linkedByUsername;
    }

    public OffsetDateTime getLinkedAt() {
        return linkedAt;
    }

    public void setLinkedAt(OffsetDateTime linkedAt) {
        this.linkedAt = linkedAt;
    }

    public String getLinkingReason() {
        return linkingReason;
    }

    public void setLinkingReason(String linkingReason) {
        this.linkingReason = linkingReason;
    }
}