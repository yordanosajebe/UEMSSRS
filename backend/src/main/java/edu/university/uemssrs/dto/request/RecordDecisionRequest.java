package edu.university.uemssrs.dto.request;

import edu.university.uemssrs.entity.DecisionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class RecordDecisionRequest {

    @NotNull(message = "Decision type is required")
    private DecisionType decisionType;

    @NotBlank(message = "Decision rationale is required")
    @Size(max = 5000, message = "Rationale cannot exceed 5000 characters")
    private String rationale;

    @Size(max = 100, message = "Decision reference cannot exceed 100 characters")
    private String decisionReference;

    @Size(max = 3000, message = "Administrative notes cannot exceed 3000 characters")
    private String administrativeNotes;

    public RecordDecisionRequest() {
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

    public String getAdministrativeNotes() {
        return administrativeNotes;
    }

    public void setAdministrativeNotes(String administrativeNotes) {
        this.administrativeNotes = administrativeNotes;
    }
}