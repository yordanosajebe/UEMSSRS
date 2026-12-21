package edu.university.uemssrs.dto.response;

import edu.university.uemssrs.entity.CaseStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public class CaseStatusHistoryResponse {

    private UUID id;
    private UUID caseId;
    private CaseStatus previousStatus;
    private CaseStatus newStatus;
    private UUID changedById;
    private String changeReason;
    private OffsetDateTime changedAt;

    public CaseStatusHistoryResponse() {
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

    public CaseStatus getPreviousStatus() {
        return previousStatus;
    }

    public void setPreviousStatus(CaseStatus previousStatus) {
        this.previousStatus = previousStatus;
    }

    public CaseStatus getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(CaseStatus newStatus) {
        this.newStatus = newStatus;
    }

    public UUID getChangedById() {
        return changedById;
    }

    public void setChangedById(UUID changedById) {
        this.changedById = changedById;
    }

    public String getChangeReason() {
        return changeReason;
    }

    public void setChangeReason(String changeReason) {
        this.changeReason = changeReason;
    }

    public OffsetDateTime getChangedAt() {
        return changedAt;
    }

    public void setChangedAt(OffsetDateTime changedAt) {
        this.changedAt = changedAt;
    }
}