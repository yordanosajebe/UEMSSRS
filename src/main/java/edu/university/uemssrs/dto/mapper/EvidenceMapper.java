package edu.university.uemssrs.dto.mapper;

import edu.university.uemssrs.dto.response.EvidenceResponse;
import edu.university.uemssrs.entity.Evidence;
import org.springframework.stereotype.Component;

@Component
public class EvidenceMapper {

    public EvidenceResponse toResponse(Evidence evidence) {

        if (evidence == null) {
            return null;
        }

        EvidenceResponse response = new EvidenceResponse();

        response.setId(evidence.getId());

        if (evidence.getSafeguardingCase() != null) {
            response.setCaseId(
                    evidence.getSafeguardingCase().getId()
            );
        }

        if (evidence.getReport() != null) {
            response.setReportId(
                    evidence.getReport().getId()
            );
        }

        boolean isAnonymousReportEvidence = evidence.getReport() != null
                && evidence.getReport().isAnonymous();

        if (!isAnonymousReportEvidence && evidence.getUploadedBy() != null) {
            response.setUploadedById(
                    evidence.getUploadedBy().getId()
            );
        }

        response.setOriginalFileName(evidence.getOriginalFileName());
        response.setContentType(evidence.getContentType());
        response.setFileSize(evidence.getFileSize());
        response.setFileChecksum(evidence.getFileChecksum());
        response.setDescription(evidence.getDescription());
        response.setUploadedAt(evidence.getUploadedAt());
        response.setStatus(evidence.getStatus());

        return response;
    }
}