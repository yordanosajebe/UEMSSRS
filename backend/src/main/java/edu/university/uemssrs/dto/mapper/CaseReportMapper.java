package edu.university.uemssrs.dto.mapper;

import edu.university.uemssrs.dto.response.CaseReportResponse;
import edu.university.uemssrs.entity.CaseReport;
import org.springframework.stereotype.Component;

@Component
public class CaseReportMapper {

    public CaseReportResponse toResponse(CaseReport caseReport) {

        if (caseReport == null) {
            return null;
        }

        CaseReportResponse response = new CaseReportResponse();

        response.setId(caseReport.getId());

        if (caseReport.getSafeguardingCase() != null) {
            response.setCaseId(
                    caseReport.getSafeguardingCase().getId()
            );
        }

        if (caseReport.getReport() != null) {
            response.setReportId(
                    caseReport.getReport().getId()
            );
        }

        if (caseReport.getLinkedBy() != null) {
            response.setLinkedById(
                    caseReport.getLinkedBy().getId()
            );

            response.setLinkedByUsername(
                    caseReport.getLinkedBy().getUsername()
            );
        }

        response.setLinkedAt(caseReport.getLinkedAt());
        response.setLinkingReason(caseReport.getLinkingReason());

        return response;
    }
}