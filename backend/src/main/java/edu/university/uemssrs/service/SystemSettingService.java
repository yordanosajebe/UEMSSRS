package edu.university.uemssrs.service;

import edu.university.uemssrs.entity.SystemSetting;
import edu.university.uemssrs.repository.SafeguardingCaseRepository;
import edu.university.uemssrs.repository.SystemSettingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
@Transactional
public class SystemSettingService {

    private final SystemSettingRepository systemSettingRepository;
    private final SafeguardingCaseRepository caseRepository;

    public SystemSettingService(
            SystemSettingRepository systemSettingRepository,
            SafeguardingCaseRepository caseRepository) {
        this.systemSettingRepository = systemSettingRepository;
        this.caseRepository = caseRepository;
    }

    public SystemSetting getOrCreateSettings() {
        return systemSettingRepository.findById(SystemSetting.DEFAULT_ID)
                .orElseGet(() -> systemSettingRepository.save(new SystemSetting()));
    }

    public SystemSetting updateSettings(Map<String, Object> payload) {
        SystemSetting current = getOrCreateSettings();
        if (payload == null) {
            return current;
        }

        if (payload.containsKey("systemName") && payload.get("systemName") != null) {
            String value = String.valueOf(payload.get("systemName")).trim();
            if (!value.isEmpty()) {
                current.setSystemName(value);
            }
        }
        if (payload.containsKey("universityName") && payload.get("universityName") != null) {
            String value = String.valueOf(payload.get("universityName")).trim();
            if (!value.isEmpty()) {
                current.setUniversityName(value);
            }
        }
        if (payload.containsKey("contactEmail") && payload.get("contactEmail") != null) {
            String value = String.valueOf(payload.get("contactEmail")).trim();
            if (!value.isEmpty()) {
                current.setContactEmail(value);
            }
        }
        if (payload.containsKey("casePrefix") && payload.get("casePrefix") != null) {
            String value = String.valueOf(payload.get("casePrefix")).trim().toUpperCase();
            if (!value.isEmpty()) {
                current.setCasePrefix(value);
            }
        }
        if (payload.containsKey("startingNumber") && payload.get("startingNumber") != null) {
            String value = String.valueOf(payload.get("startingNumber")).trim();
            if (!value.isEmpty()) {
                current.setStartingNumber(value);
            }
        }
        if (payload.containsKey("emailNotifications")) {
            current.setEmailNotifications(Boolean.parseBoolean(String.valueOf(payload.get("emailNotifications"))));
        }
        if (payload.containsKey("newReportNotifications")) {
            current.setNewReportNotifications(Boolean.parseBoolean(String.valueOf(payload.get("newReportNotifications"))));
        }
        if (payload.containsKey("caseUpdateNotifications")) {
            current.setCaseUpdateNotifications(Boolean.parseBoolean(String.valueOf(payload.get("caseUpdateNotifications"))));
        }
        if (payload.containsKey("sessionTimeout") && payload.get("sessionTimeout") != null) {
            current.setSessionTimeout(String.valueOf(payload.get("sessionTimeout")).trim());
        }
        if (payload.containsKey("maxLoginAttempts") && payload.get("maxLoginAttempts") != null) {
            current.setMaxLoginAttempts(String.valueOf(payload.get("maxLoginAttempts")).trim());
        }
        if (payload.containsKey("smtpEnabled")) {
            current.setSmtpEnabled(Boolean.parseBoolean(String.valueOf(payload.get("smtpEnabled"))));
        }
        if (payload.containsKey("smtpHost")) {
            Object hostVal = payload.get("smtpHost");
            String host = hostVal == null ? "" : String.valueOf(hostVal).trim();
            current.setSmtpHost(host.isEmpty() ? null : host);
        }
        if (payload.containsKey("smtpPort") && payload.get("smtpPort") != null) {
            String port = String.valueOf(payload.get("smtpPort")).trim();
            current.setSmtpPort(port.isEmpty() ? "587" : port);
        }
        if (payload.containsKey("smtpUsername")) {
            Object userVal = payload.get("smtpUsername");
            String username = userVal == null ? "" : String.valueOf(userVal).trim();
            current.setSmtpUsername(username.isEmpty() ? null : username);
        }
        if (payload.containsKey("smtpPassword") && payload.get("smtpPassword") != null) {
            String password = String.valueOf(payload.get("smtpPassword"));
            if (!password.isBlank() && !"********".equals(password.trim())) {
                current.setSmtpPassword(password);
            }
        }

        return systemSettingRepository.save(current);
    }

    public Map<String, Object> toFullResponse(SystemSetting setting) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("systemName", setting.getSystemName());
        map.put("universityName", setting.getUniversityName());
        map.put("contactEmail", setting.getContactEmail());
        map.put("casePrefix", setting.getCasePrefix());
        map.put("startingNumber", setting.getStartingNumber());
        map.put("emailNotifications", setting.isEmailNotifications());
        map.put("newReportNotifications", setting.isNewReportNotifications());
        map.put("caseUpdateNotifications", setting.isCaseUpdateNotifications());
        map.put("sessionTimeout", setting.getSessionTimeout());
        map.put("maxLoginAttempts", setting.getMaxLoginAttempts());
        map.put("smtpEnabled", setting.isSmtpEnabled());
        map.put("smtpHost", setting.getSmtpHost() != null ? setting.getSmtpHost() : "");
        map.put("smtpPort", setting.getSmtpPort() != null ? setting.getSmtpPort() : "587");
        map.put("smtpUsername", setting.getSmtpUsername() != null ? setting.getSmtpUsername() : "");
        map.put("smtpPasswordConfigured", setting.getSmtpPassword() != null && !setting.getSmtpPassword().isBlank());
        map.put("smtpPassword", "");
        map.put("updatedAt", setting.getUpdatedAt());
        return map;
    }

    public Map<String, Object> toPublicResponse(SystemSetting setting) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("systemName", setting.getSystemName());
        map.put("universityName", setting.getUniversityName());
        map.put("contactEmail", setting.getContactEmail());
        map.put("casePrefix", setting.getCasePrefix());
        map.put("emailNotifications", setting.isEmailNotifications());
        return map;
    }

    public String generateNextCaseReference() {
        SystemSetting setting = getOrCreateSettings();
        String prefix = (setting.getCasePrefix() == null || setting.getCasePrefix().isBlank())
                ? "BDU"
                : setting.getCasePrefix().trim().toUpperCase();
        String year = (setting.getStartingNumber() == null || setting.getStartingNumber().isBlank())
                ? "2026"
                : setting.getStartingNumber().trim();

        long sequence = caseRepository.count() + 1;
        String candidate = "%s-%s-%03d".formatted(prefix, year, sequence);
        while (caseRepository.existsByCaseReference(candidate)) {
            sequence++;
            candidate = "%s-%s-%03d".formatted(prefix, year, sequence);
        }
        return candidate;
    }
}
