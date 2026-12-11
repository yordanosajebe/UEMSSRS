package edu.university.uemssrs.dto.mapper;

import edu.university.uemssrs.dto.response.CaseStatusHistoryResponse;
import edu.university.uemssrs.entity.CaseStatusHistory;
import org.springframework.stereotype.Component;

@Component
public class CaseStatusHistoryMapper {

    public CaseStatusHistoryResponse toResponse(
            CaseStatusHistory history) {

        if (history == null) {
            return null;
        }

        CaseStatusHistoryResponse response =
                new CaseStatusHistoryResponse();

        response.setId(history.getId());

        if (history.getSafeguardingCase() != null) {
            response.setCaseId(
                    history.getSafeguardingCase().getId()
            );
        }

        response.setPreviousStatus(history.getPreviousStatus());
        response.setNewStatus(history.getNewStatus());

        if (history.getChangedBy() != null) {
            response.setChangedById(
                    history.getChangedBy().getId()
            );
        }

        response.setChangeReason(history.getChangeReason());
        response.setChangedAt(history.getChangedAt());

        return response;
    }
}