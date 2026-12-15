package edu.university.uemssrs.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

@Entity
@Table(name = "system_settings")
public class SystemSetting {

    @Id
    @Column(name = "setting_key", length = 50)
    private String settingKey = "DEFAULT";

    @NotBlank
    @Size(max = 200)
    @Column(name = "system_name", nullable = false, length = 200)
    private String systemName = "University Ethics, Misconduct and Safeguarding Reporting System";

    @NotBlank
    @Size(max = 150)
    @Column(name = "university_name", nullable = false, length = 150)
    private String universityName = "Bahir Dar University";

    @NotBlank
    @Size(max = 150)
    @Column(name = "contact_email", nullable = false, length = 150)
    private String contactEmail = "safeguarding@bdu.edu.et";

    @NotBlank
    @Size(max = 15)
    @Column(name = "case_prefix", nullable = false, length = 15)
    private String casePrefix = "BDU";

    @Size(max = 10)
    @Column(name = "starting_number", length = 10)
    private String startingNumber = "2026";

    @Column(name = "email_notifications", nullable = false)
    private boolean emailNotifications = true;

    @Column(name = "new_report_notifications", nullable = false)
    private boolean newReportNotifications = true;

    @Column(name = "case_update_notifications", nullable = false)
    private boolean caseUpdateNotifications = true;

    @Size(max = 10)
    @Column(name = "session_timeout", length = 10)
    private String sessionTimeout = "30";

    @Size(max = 10)
    @Column(name = "max_login_attempts", length = 10)
    private String maxLoginAttempts = "5";

    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;

    public SystemSetting() {
    }

    @PrePersist
    @PreUpdate
    protected void onSave() {
        updatedAt = OffsetDateTime.now();
    }

    public String getSettingKey() {
        return settingKey;
    }

    public String getSystemName() {
        return systemName;
    }

    public void setSystemName(String systemName) {
        this.systemName = systemName;
    }

    public String getUniversityName() {
        return universityName;
    }

    public void setUniversityName(String universityName) {
        this.universityName = universityName;
    }

    public String getContactEmail() {
        return contactEmail;
    }

    public void setContactEmail(String contactEmail) {
        this.contactEmail = contactEmail;
    }

    public String getCasePrefix() {
        return casePrefix;
    }

    public void setCasePrefix(String casePrefix) {
        this.casePrefix = casePrefix;
    }

    public String getStartingNumber() {
        return startingNumber;
    }

    public void setStartingNumber(String startingNumber) {
        this.startingNumber = startingNumber;
    }

    public boolean isEmailNotifications() {
        return emailNotifications;
    }

    public void setEmailNotifications(boolean emailNotifications) {
        this.emailNotifications = emailNotifications;
    }

    public boolean isNewReportNotifications() {
        return newReportNotifications;
    }

    public void setNewReportNotifications(boolean newReportNotifications) {
        this.newReportNotifications = newReportNotifications;
    }

    public boolean isCaseUpdateNotifications() {
        return caseUpdateNotifications;
    }

    public void setCaseUpdateNotifications(boolean caseUpdateNotifications) {
        this.caseUpdateNotifications = caseUpdateNotifications;
    }

    public String getSessionTimeout() {
        return sessionTimeout;
    }

    public void setSessionTimeout(String sessionTimeout) {
        this.sessionTimeout = sessionTimeout;
    }

    public String getMaxLoginAttempts() {
        return maxLoginAttempts;
    }

    public void setMaxLoginAttempts(String maxLoginAttempts) {
        this.maxLoginAttempts = maxLoginAttempts;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }
}
