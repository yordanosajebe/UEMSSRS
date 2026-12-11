package edu.university.uemssrs.dto.mapper;

import edu.university.uemssrs.dto.response.ReportResponse;
import edu.university.uemssrs.entity.Report;
import org.springframework.stereotype.Component;

@Component
public class ReportMapper {

    public ReportResponse toResponse(Report report) {

        if (report == null) {
            return null;
        }

        ReportResponse response = new ReportResponse();

        response.setId(report.getId());
        response.setTitle(report.getTitle());
        response.setDescription(report.getDescription());
        response.setAnonymous(report.isAnonymous());
        response.setStatus(report.getStatus());

        if (report.getCategory() != null) {
            response.setCategoryId(report.getCategory().getId());
            response.setCategoryName(report.getCategory().getName());
        }

        response.setSubmittedAt(report.getSubmittedAt());

        return response;
    }
}