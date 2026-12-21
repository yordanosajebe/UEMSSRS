package edu.university.uemssrs.dto.mapper;

import edu.university.uemssrs.dto.response.CaseResponse;
import edu.university.uemssrs.entity.SafeguardingCase;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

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
        response.setCategoryName(safeguardingCase.getCategoryName());
        response.setPriority(safeguardingCase.getPriority() != null ? safeguardingCase.getPriority() : "Medium");
        response.setLocation(safeguardingCase.getLocation());
        response.setIncidentDate(safeguardingCase.getIncidentDate());
        response.setAnonymous(safeguardingCase.isAnonymous());
        response.setCreatedAt(safeguardingCase.getCreatedAt());
        response.setUpdatedAt(safeguardingCase.getUpdatedAt());

        if (!safeguardingCase.isAnonymous()
                && (safeguardingCase.getReporterName() != null || safeguardingCase.getReporterEmail() != null)) {
            Map<String, String> reporterInfo = new LinkedHashMap<>();
            if (safeguardingCase.getReporterName() != null) {
                reporterInfo.put("name", safeguardingCase.getReporterName());
            }
            if (safeguardingCase.getReporterEmail() != null) {
                reporterInfo.put("email", safeguardingCase.getReporterEmail());
            }
            if (safeguardingCase.getReporterPhone() != null) {
                reporterInfo.put("phone", safeguardingCase.getReporterPhone());
            }
            if (safeguardingCase.getReporterAffiliation() != null) {
                reporterInfo.put("role", safeguardingCase.getReporterAffiliation());
            }
            response.setReporter(reporterInfo);
        }

        return response;
    }
}