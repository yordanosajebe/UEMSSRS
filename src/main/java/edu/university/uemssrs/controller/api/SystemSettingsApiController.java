package edu.university.uemssrs.controller.api;

import edu.university.uemssrs.entity.SystemSetting;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.repository.SystemSettingRepository;
import edu.university.uemssrs.security.ClientIpResolver;
import edu.university.uemssrs.security.CurrentUserService;
import edu.university.uemssrs.service.AuditEventService;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class SystemSettingsApiController {

    private static final String DEFAULT_KEY = "DEFAULT";

    private final SystemSettingRepository settingRepository;
    private final CurrentUserService currentUserService;
    private final AuditEventService auditEventService;

    public SystemSettingsApiController(
            SystemSettingRepository settingRepository,
            CurrentUserService currentUserService,
            AuditEventService auditEventService) {
        this.settingRepository = settingRepository;
        this.currentUserService = currentUserService;
        this.auditEventService = auditEventService;
    }

    @GetMapping("/settings/public")
    public ResponseEntity<Map<String, String>> getPublicSettings() {
        SystemSetting setting = getOrCreate();
        Map<String, String> payload = new LinkedHashMap<>();
        payload.put("systemName", setting.getSystemName());
        payload.put("universityName", setting.getUniversityName());
        payload.put("contactEmail", setting.getContactEmail());
        payload.put("casePrefix", setting.getCasePrefix());
        return ResponseEntity.ok(payload);
    }

    @GetMapping("/admin/settings")
    @PreAuthorize("hasRole('SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<SystemSetting> getAdminSettings() {
        return ResponseEntity.ok(getOrCreate());
    }

    @PutMapping("/admin/settings")
    @PreAuthorize("hasRole('SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<SystemSetting> updateAdminSettings(
            @RequestBody Map<String, Object> body,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        User admin = currentUserService.getRequiredUser(authentication);
        SystemSetting setting = getOrCreate();

        if (body.get("systemName") instanceof String s && !s.isBlank()) {
            setting.setSystemName(s.trim());
        }
        if (body.get("universityName") instanceof String s && !s.isBlank()) {
            setting.setUniversityName(s.trim());
        }
        if (body.get("contactEmail") instanceof String s && !s.isBlank()) {
            setting.setContactEmail(s.trim());
        }
        if (body.get("casePrefix") instanceof String s && !s.isBlank()) {
            setting.setCasePrefix(s.trim().toUpperCase());
        }
        if (body.get("startingNumber") != null) {
            setting.setStartingNumber(String.valueOf(body.get("startingNumber")).trim());
        }
        if (body.get("emailNotifications") instanceof Boolean b) {
            setting.setEmailNotifications(b);
        }
        if (body.get("newReportNotifications") instanceof Boolean b) {
            setting.setNewReportNotifications(b);
        }
        if (body.get("caseUpdateNotifications") instanceof Boolean b) {
            setting.setCaseUpdateNotifications(b);
        }
        if (body.get("sessionTimeout") != null) {
            setting.setSessionTimeout(String.valueOf(body.get("sessionTimeout")).trim());
        }
        if (body.get("maxLoginAttempts") != null) {
            setting.setMaxLoginAttempts(String.valueOf(body.get("maxLoginAttempts")).trim());
        }

        SystemSetting saved = settingRepository.save(setting);
        auditEventService.recordEvent(
                admin,
                "SYSTEM_SETTINGS_UPDATED",
                "SystemSetting",
                DEFAULT_KEY,
                "Updated UEMSSRS system configuration settings.",
                ClientIpResolver.resolve(httpRequest)
        );
        return ResponseEntity.ok(saved);
    }

    private SystemSetting getOrCreate() {
        return settingRepository.findById(DEFAULT_KEY).orElseGet(SystemSetting::new);
    }
}
