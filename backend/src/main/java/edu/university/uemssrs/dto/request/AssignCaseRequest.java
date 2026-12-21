package edu.university.uemssrs.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public class AssignCaseRequest {

    @NotNull(message = "Assigned user ID is required")
    private UUID assignedUserId;

    @NotNull(message = "Role ID is required")
    private UUID roleId;

    @Size(max = 1000, message = "Assignment notes cannot exceed 1000 characters")
    private String assignmentNotes;

    @NotBlank(message = "Assignment reason is required")
    @Size(max = 1000, message = "Assignment reason cannot exceed 1000 characters")
    private String assignmentReason;

    public AssignCaseRequest() {
    }

    public UUID getAssignedUserId() {
        return assignedUserId;
    }

    public void setAssignedUserId(UUID assignedUserId) {
        this.assignedUserId = assignedUserId;
    }

    public UUID getRoleId() {
        return roleId;
    }

    public void setRoleId(UUID roleId) {
        this.roleId = roleId;
    }

    public String getAssignmentNotes() {
        return assignmentNotes;
    }

    public void setAssignmentNotes(String assignmentNotes) {
        this.assignmentNotes = assignmentNotes;
    }

    public String getAssignmentReason() {
        return assignmentReason;
    }

    public void setAssignmentReason(String assignmentReason) {
        this.assignmentReason = assignmentReason;
    }
}