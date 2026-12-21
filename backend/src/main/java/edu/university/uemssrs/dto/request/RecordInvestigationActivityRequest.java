package edu.university.uemssrs.dto.request;

import edu.university.uemssrs.entity.InvestigationActivityType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public class RecordInvestigationActivityRequest {

    @NotNull(message = "Activity type is required")
    private InvestigationActivityType activityType;

    @NotBlank(message = "Activity description is required")
    @Size(max = 3000, message = "Description cannot exceed 3000 characters")
    private String description;

    private OffsetDateTime activityDate;

    @Size(max = 3000, message = "Outcome notes cannot exceed 3000 characters")
    private String outcomeNotes;

    public RecordInvestigationActivityRequest() {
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
}