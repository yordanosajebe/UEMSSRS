package edu.university.uemssrs.dto.request;

import edu.university.uemssrs.entity.ReportStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class UpdateReportStatusRequest {

    @NotNull(message = "New report status is required")
    private ReportStatus newStatus;

    @NotBlank(message = "A reason for the status change is required")
    @Size(max = 1000, message = "Change reason cannot exceed 1000 characters")
    private String changeReason;

    public UpdateReportStatusRequest() {
    }

    public ReportStatus getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(ReportStatus newStatus) {
        this.newStatus = newStatus;
    }

    public String getChangeReason() {
        return changeReason;
    }

    public void setChangeReason(String changeReason) {
        this.changeReason = changeReason;
    }
}