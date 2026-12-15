package edu.university.uemssrs.dto.mapper;

import edu.university.uemssrs.dto.response.ReportResponse;
import edu.university.uemssrs.entity.Report;
import org.springframework.stereotype.Component;

@Component
public class ReportMapper {

    public ReportResponse toResponse(Report report) {
        return mapBase(report, false);
    }

    /**
     * Maps a report for authorized safeguarding officers.
     * Enforces privacy safeguard: anonymous reports never expose reporter identity.
     */
    public ReportResponse toOfficerResponse(Report report) {
        return mapBase(report, true);
    }

    private ReportResponse mapBase(Report report, boolean includeReporterIfIdentified) {
        if (report == null) {
            return null;
        }

        ReportResponse response = new ReportResponse();

        response.setId(report.getId());
        response.setReportReference(report.getReportReference());
        response.setTitle(report.getTitle());
        response.setDescription(report.getDescription());
        response.setAnonymous(report.isAnonymous());
        response.setStatus(report.getStatus());
        response.setPriority(report.getPriority());
        response.setIncidentDate(report.getIncidentDate());
        response.setLocation(report.getLocation());

        if (report.getCategory() != null) {
            response.setCategoryId(report.getCategory().getId());
            response.setCategoryName(report.getCategory().getName());
        }

        if (includeReporterIfIdentified && !report.isAnonymous()) {
            if (report.getReporter() != null) {
                response.setReporterId(report.getReporter().getId());
                response.setReporterUsername(report.getReporter().getUsername());
                String fullName = (report.getReporter().getFirstName() + " " + report.getReporter().getLastName()).trim();
                response.setReporterName(fullName);
            }
            response.setContactName(report.getContactName());
            response.setContactEmail(report.getContactEmail());
            response.setContactPhone(report.getContactPhone());
            response.setContactAffiliation(report.getContactAffiliation());
        }

        response.setSubmittedAt(report.getSubmittedAt());

        return response;
    }
}