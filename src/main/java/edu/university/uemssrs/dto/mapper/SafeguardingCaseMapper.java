package edu.university.uemssrs.dto.mapper;

import edu.university.uemssrs.dto.response.CaseResponse;
import edu.university.uemssrs.entity.SafeguardingCase;
import org.springframework.stereotype.Component;

@Component
public class SafeguardingCaseMapper {

    public CaseResponse toResponse(SafeguardingCase safeguardingCase) {

        if (safeguardingCase == null) {
            return null;
        }

        CaseResponse response = new CaseResponse();

        response.setId(safeguardingCase.getId());
        response.setCaseReference(safeguardingCase.getCaseReference());
        response.setTitle(safeguardingCase.getTitle());
        response.setSummary(safeguardingCase.getSummary());
        response.setStatus(safeguardingCase.getStatus());
        response.setCreatedAt(safeguardingCase.getCreatedAt());
        response.setUpdatedAt(safeguardingCase.getUpdatedAt());

        return response;
    }
}