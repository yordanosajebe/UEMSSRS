package edu.university.uemssrs.dto.mapper;

import edu.university.uemssrs.dto.response.InvestigationActivityResponse;
import edu.university.uemssrs.entity.InvestigationActivity;
import org.springframework.stereotype.Component;

@Component
public class InvestigationActivityMapper {

    public InvestigationActivityResponse toResponse(
            InvestigationActivity activity) {

        if (activity == null) {
            return null;
        }

        InvestigationActivityResponse response =
                new InvestigationActivityResponse();

        response.setId(activity.getId());

        if (activity.getSafeguardingCase() != null) {
            response.setCaseId(
                    activity.getSafeguardingCase().getId()
            );
        }

        if (activity.getPerformedBy() != null) {
            response.setPerformedById(
                    activity.getPerformedBy().getId()
            );

            response.setPerformedByUsername(
                    activity.getPerformedBy().getUsername()
            );
        }

        response.setActivityType(activity.getActivityType());
        response.setDescription(activity.getDescription());
        response.setActivityDate(activity.getActivityDate());
        response.setOutcomeNotes(activity.getOutcomeNotes());
        response.setRecordedAt(activity.getRecordedAt());

        return response;
    }
}