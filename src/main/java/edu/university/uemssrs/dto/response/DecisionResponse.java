package edu.university.uemssrs.dto.response;

import edu.university.uemssrs.entity.DecisionType;

import java.time.OffsetDateTime;
import java.util.UUID;

public class DecisionResponse {

    private UUID id;
    private UUID caseId;
    private UUID decidedById;
    private String decidedByUsername;
    private DecisionType decisionType;
    private String rationale;
    private String decisionReference;
    private OffsetDateTime decidedAt;
    private OffsetDateTime recordedAt;
    private String administrativeNotes;

    public DecisionResponse() {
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

    public UUID getDecidedById() {
        return decidedById;
    }

    public void setDecidedById(UUID decidedById) {
        this.decidedById = decidedById;
    }

    public String getDecidedByUsername() {
        return decidedByUsername;
    }

    public void setDecidedByUsername(String decidedByUsername) {
        this.decidedByUsername = decidedByUsername;
    }

    public DecisionType getDecisionType() {
        return decisionType;
    }

    public void setDecisionType(DecisionType decisionType) {
        this.decisionType = decisionType;
    }

    public String getRationale() {
        return rationale;
    }

    public void setRationale(String rationale) {
        this.rationale = rationale;
    }

    public String getDecisionReference() {
        return decisionReference;
    }

    public void setDecisionReference(String decisionReference) {
        this.decisionReference = decisionReference;
    }

    public OffsetDateTime getDecidedAt() {
        return decidedAt;
    }

    public void setDecidedAt(OffsetDateTime decidedAt) {
        this.decidedAt = decidedAt;
    }

    public OffsetDateTime getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(OffsetDateTime recordedAt) {
        this.recordedAt = recordedAt;
    }

    public String getAdministrativeNotes() {
        return administrativeNotes;
    }

    public void setAdministrativeNotes(String administrativeNotes) {
        this.administrativeNotes = administrativeNotes;
    }
}