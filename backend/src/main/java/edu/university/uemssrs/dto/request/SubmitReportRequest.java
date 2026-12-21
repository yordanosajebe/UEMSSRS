package edu.university.uemssrs.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public class SubmitReportRequest {

    @NotBlank(message = "Report title is required.")
    @Size(max = 200, message = "Report title cannot exceed 200 characters.")
    private String title;

    @NotBlank(message = "Report description is required.")
    @Size(max = 5000, message = "Report description cannot exceed 5000 characters.")
    private String description;

    private boolean anonymous;

    @NotNull(message = "Please select a report category.")
    private UUID categoryId;

    public SubmitReportRequest() {
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isAnonymous() {
        return anonymous;
    }

    public void setAnonymous(boolean anonymous) {
        this.anonymous = anonymous;
    }

    public UUID getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(UUID categoryId) {
        this.categoryId = categoryId;
    }
}
