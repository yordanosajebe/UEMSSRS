package edu.university.uemssrs.dto.response;

import edu.university.uemssrs.entity.InvestigationActivityType;

import java.time.OffsetDateTime;
import java.util.UUID;

public class InvestigationActivityResponse {

    private UUID id;
    private UUID caseId;
    private UUID performedById;
    private String performedByUsername;
    private InvestigationActivityType activityType;
    private String description;
    private OffsetDateTime activityDate;
    private String outcomeNotes;
    private OffsetDateTime recordedAt;

    public InvestigationActivityResponse() {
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

    public UUID getPerformedById() {
        return performedById;
    }

    public void setPerformedById(UUID performedById) {
        this.performedById = performedById;
    }

    public String getPerformedByUsername() {
        return performedByUsername;
    }

    public void setPerformedByUsername(String performedByUsername) {
        this.performedByUsername = performedByUsername;
    }

    public InvestigationActivityType getActivityType() {
        return activityType;
    }

    public void setActivityType(InvestigationActivityType activityType) {
        this.activityType = activityType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public OffsetDateTime getActivityDate() {
        return activityDate;
    }

    public void setActivityDate(OffsetDateTime activityDate) {
        this.activityDate = activityDate;
    }

    public String getOutcomeNotes() {
        return outcomeNotes;
    }

    public void setOutcomeNotes(String outcomeNotes) {
        this.outcomeNotes = outcomeNotes;
    }

    public OffsetDateTime getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(OffsetDateTime recordedAt) {
        this.recordedAt = recordedAt;
    }
}