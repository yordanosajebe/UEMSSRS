package edu.university.uemssrs.dto.mapper;

import edu.university.uemssrs.dto.response.CaseAssignmentResponse;
import edu.university.uemssrs.entity.CaseAssignment;
import org.springframework.stereotype.Component;

@Component
public class CaseAssignmentMapper {

    public CaseAssignmentResponse toResponse(CaseAssignment assignment) {

        if (assignment == null) {
            return null;
        }

        CaseAssignmentResponse response = new CaseAssignmentResponse();

        response.setId(assignment.getId());

        if (assignment.getSafeguardingCase() != null) {
            response.setCaseId(
                    assignment.getSafeguardingCase().getId()
            );
        }

        if (assignment.getAssignedUser() != null) {
            response.setAssignedUserId(
                    assignment.getAssignedUser().getId()
            );

            response.setAssignedUsername(
                    assignment.getAssignedUser().getUsername()
            );
        }

        if (assignment.getAssignedBy() != null) {
            response.setAssignedById(
                    assignment.getAssignedBy().getId()
            );
        }

        if (assignment.getRole() != null
                && assignment.getRole().getName() != null) {

            response.setRoleName(
                    assignment.getRole().getName().name()
            );
        }

        response.setAssignedAt(assignment.getAssignedAt());
        response.setAssignmentNotes(assignment.getAssignmentNotes());
        response.setActive(assignment.isActive());
        response.setEndedAt(assignment.getEndedAt());

        if (assignment.getEndedBy() != null) {
            response.setEndedById(
                    assignment.getEndedBy().getId()
            );
        }

        response.setEndReason(assignment.getEndReason());

        return response;
    }
}