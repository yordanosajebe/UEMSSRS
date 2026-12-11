package edu.university.uemssrs.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class LinkReportToCaseRequest {

    @NotBlank(message = "A linking reason is required")
    @Size(max = 1000, message = "Linking reason cannot exceed 1000 characters")
    private String linkingReason;

    public LinkReportToCaseRequest() {
    }

    public String getLinkingReason() {
        return linkingReason;
    }

    public void setLinkingReason(String linkingReason) {
        this.linkingReason = linkingReason;
    }
}