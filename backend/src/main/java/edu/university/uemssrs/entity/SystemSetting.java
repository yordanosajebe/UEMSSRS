package edu.university.uemssrs.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;

@Entity
@Table(name = "system_settings")
public class SystemSetting {

    public static final String DEFAULT_ID = "DEFAULT";

    @Id
    @Column(length = 30)
    private String id = DEFAULT_ID;

    @Column(name = "system_name", nullable = false, length = 255)
    private String systemName = "University Ethics, Misconduct and Safeguarding Reporting System";

    @Column(name = "university_name", nullable = false, length = 200)
    private String universityName = "Bahir Dar University";

    @Column(name = "contact_email", nullable = false, length = 150)
    private String contactEmail = "safeguarding@bdu.edu.et";

    @Column(name = "case_prefix", nullable = false, length = 15)
    private String casePrefix = "BDU";

    @Column(name = "starting_number", nullable = false, length = 10)
    private String startingNumber = "2026";

    @Column(name = "email_notifications", nullable = false)
    private boolean emailNotifications = true;

    @Column(name = "new_report_notifications", nullable = false)
    private boolean newReportNotifications = true;

    @Column(name = "case_update_notifications", nullable = false)
    private boolean caseUpdateNotifications = true;

    @Column(name = "session_timeout", nullable = false, length = 10)
    private String sessionTimeout = "30";

    @Column(name = "max_login_attempts", nullable = false, length = 10)
    private String maxLoginAttempts = "5";

    @Column(name = "smtp_enabled")
    private Boolean smtpEnabled = Boolean.FALSE;

    @Column(name = "smtp_host", length = 200)
    private String smtpHost;

    @Column(name = "smtp_port", length = 10)
    private String smtpPort = "587";

    @Column(name = "smtp_username", length = 150)
    private String smtpUsername;

    @Column(name = "smtp_password", length = 255)
    private String smtpPassword;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    public SystemSetting() {
    }

    @PrePersist
    @PreUpdate
    protected void onSave() {
        updatedAt = OffsetDateTime.now();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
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

    public boolean isSmtpEnabled() {
        return Boolean.TRUE.equals(smtpEnabled);
    }

    public void setSmtpEnabled(boolean smtpEnabled) {
        this.smtpEnabled = smtpEnabled;
    }

    public String getSmtpHost() {
        return smtpHost;
    }

    public void setSmtpHost(String smtpHost) {
        this.smtpHost = smtpHost;
    }

    public String getSmtpPort() {
        return smtpPort;
    }

    public void setSmtpPort(String smtpPort) {
        this.smtpPort = smtpPort;
    }

    public String getSmtpUsername() {
        return smtpUsername;
    }

    public void setSmtpUsername(String smtpUsername) {
        this.smtpUsername = smtpUsername;
    }

    public String getSmtpPassword() {
        return smtpPassword;
    }

    public void setSmtpPassword(String smtpPassword) {
        this.smtpPassword = smtpPassword;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }
}
