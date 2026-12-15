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

    @Size(max = 20)
    private String priority;

    @Size(max = 30)
    private String incidentDate;

    @Size(max = 255)
    private String location;

    private ReporterContact reporter;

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

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public String getIncidentDate() {
        return incidentDate;
    }

    public void setIncidentDate(String incidentDate) {
        this.incidentDate = incidentDate;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public ReporterContact getReporter() {
        return reporter;
    }

    public void setReporter(ReporterContact reporter) {
        this.reporter = reporter;
    }

    public static class ReporterContact {
        @Size(max = 150)
        private String name;
        @Size(max = 150)
        private String email;
        @Size(max = 50)
        private String phone;
        @Size(max = 100)
        private String role;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getPhone() {
            return phone;
        }

        public void setPhone(String phone) {
            this.phone = phone;
        }

        public String getRole() {
            return role;
        }

        public void setRole(String role) {
            this.role = role;
        }
    }
}
