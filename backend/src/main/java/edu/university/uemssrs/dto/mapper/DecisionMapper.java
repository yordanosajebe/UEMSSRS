package edu.university.uemssrs.dto.mapper;

import edu.university.uemssrs.dto.response.DecisionResponse;
import edu.university.uemssrs.entity.Decision;
import org.springframework.stereotype.Component;

@Component
public class DecisionMapper {

    public DecisionResponse toResponse(Decision decision) {

        if (decision == null) {
            return null;
        }

        DecisionResponse response = new DecisionResponse();

        response.setId(decision.getId());

        if (decision.getSafeguardingCase() != null) {
            response.setCaseId(
                    decision.getSafeguardingCase().getId()
            );
        }

        if (decision.getDecidedBy() != null) {
            response.setDecidedById(
                    decision.getDecidedBy().getId()
            );

            response.setDecidedByUsername(
                    decision.getDecidedBy().getUsername()
            );
        }

        response.setDecisionType(decision.getDecisionType());
        response.setRationale(decision.getRationale());
        response.setDecisionReference(decision.getDecisionReference());
        response.setDecidedAt(decision.getDecidedAt());
        response.setRecordedAt(decision.getRecordedAt());
        response.setAdministrativeNotes(decision.getAdministrativeNotes());

        return response;
    }
}