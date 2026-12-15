package edu.university.uemssrs.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload to open a safeguarding case directly from a submitted report.
 */
public class CreateCaseFromReportRequest {

    @Size(max = 50, message = "Case reference cannot exceed 50 characters")
    private String caseReference;

    @Size(max = 200, message = "Case title cannot exceed 200 characters")
    private String title;

    @Size(max = 5000, message = "Case summary cannot exceed 5000 characters")
    private String summary;

    @NotBlank(message = "A linking reason is required")
    @Size(max = 1000, message = "Linking reason cannot exceed 1000 characters")
    private String linkingReason;

    public CreateCaseFromReportRequest() {
    }

    public String getCaseReference() {
        return caseReference;
    }

    public void setCaseReference(String caseReference) {
        this.caseReference = caseReference;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getLinkingReason() {
        return linkingReason;
    }

    public void setLinkingReason(String linkingReason) {
        this.linkingReason = linkingReason;
    }
}
