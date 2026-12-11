package edu.university.uemssrs.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class EndCaseAssignmentRequest {

    @NotBlank(message = "A reason for ending the assignment is required")
    @Size(max = 1000, message = "Reason cannot exceed 1000 characters")
    private String reason;

    public EndCaseAssignmentRequest() {
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}