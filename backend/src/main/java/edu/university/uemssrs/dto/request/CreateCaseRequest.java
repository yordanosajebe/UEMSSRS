package edu.university.uemssrs.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CreateCaseRequest {

    @NotBlank(message = "Case reference is required")
    @Size(max = 50, message = "Case reference cannot exceed 50 characters")
    private String caseReference;

    @NotBlank(message = "Case title is required")
    @Size(max = 200, message = "Case title cannot exceed 200 characters")
    private String title;

    @NotBlank(message = "Case summary is required")
    @Size(max = 5000, message = "Case summary cannot exceed 5000 characters")
    private String summary;

    public CreateCaseRequest() {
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
}