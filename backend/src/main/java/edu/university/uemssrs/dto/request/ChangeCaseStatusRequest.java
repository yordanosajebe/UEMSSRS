package edu.university.uemssrs.dto.request;

import edu.university.uemssrs.entity.CaseStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ChangeCaseStatusRequest {

    @NotNull(message = "New case status is required")
    private CaseStatus newStatus;

    @NotBlank(message = "A reason for the status change is required")
    @Size(max = 1000, message = "Change reason cannot exceed 1000 characters")
    private String changeReason;

    public ChangeCaseStatusRequest() {
    }

    public CaseStatus getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(CaseStatus newStatus) {
        this.newStatus = newStatus;
    }

    public String getChangeReason() {
        return changeReason;
    }

    public void setChangeReason(String changeReason) {
        this.changeReason = changeReason;
    }
}