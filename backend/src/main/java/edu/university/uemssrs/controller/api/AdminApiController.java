package edu.university.uemssrs.controller.api;

import edu.university.uemssrs.dto.mapper.AuditEventMapper;
import edu.university.uemssrs.dto.mapper.CaseCategoryMapper;
import edu.university.uemssrs.dto.mapper.ReportMapper;
import edu.university.uemssrs.dto.mapper.UserRoleMapper;
import edu.university.uemssrs.dto.response.AuditEventResponse;
import edu.university.uemssrs.dto.response.CategoryResponse;
import edu.university.uemssrs.dto.response.PageResponse;
import edu.university.uemssrs.dto.response.ReportResponse;
import edu.university.uemssrs.dto.response.UserRoleResponse;
import edu.university.uemssrs.entity.AuditEvent;
import edu.university.uemssrs.entity.CaseCategory;
import edu.university.uemssrs.entity.CaseReport;
import edu.university.uemssrs.entity.CaseStatus;
import edu.university.uemssrs.entity.Report;
import edu.university.uemssrs.entity.ReportStatus;
import edu.university.uemssrs.entity.Role;
import edu.university.uemssrs.entity.RoleName;
import edu.university.uemssrs.entity.SafeguardingCase;
import edu.university.uemssrs.entity.SystemSetting;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.entity.UserRole;
import edu.university.uemssrs.repository.CaseAssignmentRepository;
import edu.university.uemssrs.repository.CaseReportRepository;
import edu.university.uemssrs.repository.ReportRepository;
import edu.university.uemssrs.repository.RoleRepository;
import edu.university.uemssrs.repository.SafeguardingCaseRepository;
import edu.university.uemssrs.repository.UserRepository;
import edu.university.uemssrs.repository.UserRoleRepository;
import edu.university.uemssrs.security.CurrentUserService;
import edu.university.uemssrs.security.RoleBasedAccess;
import edu.university.uemssrs.service.AuditEventService;
import edu.university.uemssrs.service.CaseCategoryService;
import edu.university.uemssrs.service.CaseStatusHistoryService;
import edu.university.uemssrs.service.CaseStatusSyncService;
import edu.university.uemssrs.service.EmailNotificationService;
import edu.university.uemssrs.service.ReportService;
import edu.university.uemssrs.service.SafeguardingCaseService;
import edu.university.uemssrs.service.SystemSettingService;
import edu.university.uemssrs.service.UserRoleService;
import edu.university.uemssrs.service.UserService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Administrative REST endpoints and public system settings endpoint.
 */
@RestController
@RequestMapping("/api")
@Transactional(readOnly = true)
public class AdminApiController {

    private static final Set<RoleName> OFFICER_ROLE_NAMES = EnumSet.of(
            RoleName.INTAKE_OFFICER,
            RoleName.CASE_MANAGER,
            RoleName.INVESTIGATOR,
            RoleName.DECISION_AUTHORITY,
            RoleName.AUDITOR
    );

    private final SafeguardingCaseService caseService;
    private final SafeguardingCaseRepository caseRepository;
    private final ReportService reportService;
    private final ReportRepository reportRepository;
    private final ReportMapper reportMapper;
    private final CaseReportRepository caseReportRepository;
    private final CaseCategoryService categoryService;
    private final CaseCategoryMapper categoryMapper;
    private final UserService userService;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleService userRoleService;
    private final UserRoleRepository userRoleRepository;
    private final UserRoleMapper userRoleMapper;
    private final CaseAssignmentRepository assignmentRepository;
    private final AuditEventService auditEventService;
    private final AuditEventMapper auditEventMapper;
    private final SystemSettingService settingService;
    private final EmailNotificationService emailNotificationService;
    private final CaseStatusHistoryService caseStatusHistoryService;
    private final CaseStatusSyncService caseStatusSyncService;
    private final CurrentUserService currentUserService;

    @PersistenceContext
    private EntityManager entityManager;

    public AdminApiController(
            SafeguardingCaseService caseService,
            SafeguardingCaseRepository caseRepository,
            ReportService reportService,
            ReportRepository reportRepository,
            ReportMapper reportMapper,
            CaseReportRepository caseReportRepository,
            CaseCategoryService categoryService,
            CaseCategoryMapper categoryMapper,
            UserService userService,
            UserRepository userRepository,
            RoleRepository roleRepository,
            UserRoleService userRoleService,
            UserRoleRepository userRoleRepository,
            UserRoleMapper userRoleMapper,
            CaseAssignmentRepository assignmentRepository,
            AuditEventService auditEventService,
            AuditEventMapper auditEventMapper,
            SystemSettingService settingService,
            EmailNotificationService emailNotificationService,
            CaseStatusHistoryService caseStatusHistoryService,
            CaseStatusSyncService caseStatusSyncService,
            CurrentUserService currentUserService) {
        this.caseService = caseService;
        this.caseRepository = caseRepository;
        this.reportService = reportService;
        this.reportRepository = reportRepository;
        this.reportMapper = reportMapper;
        this.caseReportRepository = caseReportRepository;
        this.categoryService = categoryService;
        this.categoryMapper = categoryMapper;
        this.userService = userService;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userRoleService = userRoleService;
        this.userRoleRepository = userRoleRepository;
        this.userRoleMapper = userRoleMapper;
        this.assignmentRepository = assignmentRepository;
        this.auditEventService = auditEventService;
        this.auditEventMapper = auditEventMapper;
        this.settingService = settingService;
        this.emailNotificationService = emailNotificationService;
        this.caseStatusHistoryService = caseStatusHistoryService;
        this.caseStatusSyncService = caseStatusSyncService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/settings/public")
    public ResponseEntity<Map<String, Object>> getPublicSettings() {
        Map<String, Object> response = settingService.toPublicResponse(settingService.getOrCreateSettings());
        response.put("smtpConfigured", emailNotificationService.isSmtpConfigured());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/admin/dashboard")
    public ResponseEntity<Map<String, Object>> getDashboardSummary(Authentication authentication) {
        requireAdmin(authentication);
        long total = caseService.countAllCases();
        long pending = caseService.countCasesByStatus(CaseStatus.OPEN)
                + caseService.countCasesByStatus(CaseStatus.UNDER_REVIEW);
        long inProgress = caseService.countCasesByStatus(CaseStatus.INVESTIGATION)
                + caseService.countCasesByStatus(CaseStatus.PENDING_DECISION);
        long resolved = caseService.countCasesByStatus(CaseStatus.RESOLVED)
                + caseService.countCasesByStatus(CaseStatus.CLOSED);

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalReports", total);
        summary.put("pendingReports", pending);
        summary.put("inProgressReports", inProgress);
        summary.put("resolvedReports", resolved);
        return ResponseEntity.ok(summary);
    }

    @GetMapping("/admin/reports")
    public ResponseEntity<PageResponse<ReportResponse>> getAllReports(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size,
            Authentication authentication) {
        requireAdmin(authentication);
        Page<ReportResponse> result = reportService
                .getAllReports(PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100)))
                .map(reportMapper::toResponse);
        return ResponseEntity.ok(new PageResponse<>(result));
    }

    @PatchMapping("/admin/reports/{reportId}/status")
    @Transactional
    public ResponseEntity<ReportResponse> updateReportStatus(
            @PathVariable UUID reportId,
            @RequestBody Map<String, String> payload,
            Authentication authentication) {
        User admin = requireAdmin(authentication);
        Report existing = reportService.findById(reportId);
        ReportStatus previous = existing.getStatus();
        ReportStatus newStatus = ReportStatus.valueOf(
                String.valueOf(payload.get("newStatus")).trim().toUpperCase(Locale.ROOT)
        );
        Report updated = reportService.updateReportStatus(reportId, newStatus);

        String reason = payload.get("changeReason");
        SafeguardingCase linkedCase = updated.getCaseReference() == null ? null
                : caseRepository.findByCaseReferenceIgnoreCase(updated.getCaseReference()).orElse(null);
        boolean caseStatusChanged = false;
        if (linkedCase != null && previous != newStatus) {
            CaseStatus mappedStatus = mapReportStatus(newStatus);
            if (linkedCase.getStatus() != mappedStatus) {
                caseStatusHistoryService.changeCaseStatus(
                        linkedCase.getId(),
                        mappedStatus,
                        admin.getId(),
                        reason == null || reason.isBlank() ? "Report status updated by an authorized administrator." : reason
                );
                SafeguardingCase refreshed = caseService.findById(linkedCase.getId());
                caseStatusSyncService.syncAndNotifyStatusChange(refreshed, linkedCase.getStatus(), mappedStatus, reason);
                caseStatusChanged = true;
            }
        }

        String email = updated.getReporterEmail() != null
                ? updated.getReporterEmail()
                : (updated.getReporter() != null ? updated.getReporter().getEmail() : null);

        if (!caseStatusChanged && email != null && !email.isBlank() && previous != newStatus) {
            emailNotificationService.sendStatusUpdatedEmailAsync(
                    email,
                    updated.getReporterName(),
                    updated.getCaseReference() != null ? updated.getCaseReference() : updated.getId().toString(),
                    updated.getTitle(),
                    previous.name(),
                    newStatus.name(),
                    reason,
                    null
            );
        }

        recordAudit(admin, "REPORT_STATUS_UPDATED", "Report", reportId.toString(),
                "Updated report status from " + previous + " to " + newStatus);
        return ResponseEntity.ok(reportMapper.toResponse(updated));
    }

    private CaseStatus mapReportStatus(ReportStatus status) {
        return switch (status) {
            case SUBMITTED -> CaseStatus.OPEN;
            case UNDER_REVIEW -> CaseStatus.UNDER_REVIEW;
            case ACCEPTED -> CaseStatus.INVESTIGATION;
            case REFERRED -> CaseStatus.REFERRED;
            case CLOSED -> CaseStatus.CLOSED;
        };
    }

    @GetMapping("/admin/categories")
    public ResponseEntity<List<CategoryResponse>> getCategories(Authentication authentication) {
        requireAdmin(authentication);
        return ResponseEntity.ok(
                categoryService.getAllCategories().stream()
                        .map(categoryMapper::toResponse)
                        .toList()
        );
    }

    @PostMapping("/admin/categories")
    @Transactional
    public ResponseEntity<CategoryResponse> createCategory(
            @RequestBody Map<String, String> payload,
            Authentication authentication) {
        requireAdmin(authentication);
        CaseCategory created = categoryService.createCategory(
                payload.get("name"),
                payload.get("description")
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(categoryMapper.toResponse(created));
    }

    @PutMapping("/admin/categories/{categoryId}")
    @Transactional
    public ResponseEntity<CategoryResponse> updateCategory(
            @PathVariable UUID categoryId,
            @RequestBody Map<String, String> payload,
            Authentication authentication) {
        requireAdmin(authentication);
        CaseCategory updated = categoryService.updateCategory(
                categoryId,
                payload.get("name"),
                payload.get("description")
        );
        return ResponseEntity.ok(categoryMapper.toResponse(updated));
    }

    @GetMapping("/admin/officers")
    public ResponseEntity<List<Map<String, Object>>> getOfficers(Authentication authentication) {
        requireAdmin(authentication);
        List<User> allUsers = userRepository.findAll();
        List<Map<String, Object>> officers = new ArrayList<>();

        for (User u : allUsers) {
            List<UserRole> activeRoles = userRoleRepository.findByUser_IdAndActiveTrue(u.getId());
            List<UserRole> officerRoles = activeRoles.stream()
                    .filter(ur -> OFFICER_ROLE_NAMES.contains(ur.getRole().getName()))
                    .toList();
            if (!officerRoles.isEmpty()) {
                officers.add(toOfficerDto(u, officerRoles.get(0).getRole().getName().name()));
            }
        }
        return ResponseEntity.ok(officers);
    }

    @PostMapping("/admin/officers")
    @Transactional
    public ResponseEntity<Map<String, Object>> createOfficer(
            @RequestBody Map<String, String> payload,
            Authentication authentication) {
        User admin = requireAdmin(authentication);
        String tempPassword = payload.get("password");

        User created = userService.registerUser(
                payload.get("username"),
                payload.get("firstName"),
                payload.get("lastName"),
                payload.get("email"),
                tempPassword
        );

        RoleName resolvedRole = resolveOfficerRoleName(payload.get("role"));
        Role role = roleRepository.findByName(resolvedRole)
                .orElseThrow(() -> new IllegalArgumentException("Officer role not found: " + resolvedRole));
        userRoleService.assignRole(
                created.getId(),
                role.getId(),
                admin.getId(),
                "Officer account created by administrator"
        );

        recordAudit(admin, "OFFICER_CREATED", "User", created.getId().toString(),
                "Created officer account " + created.getUsername() + " with role " + resolvedRole);

        Map<String, Object> response = toOfficerDto(created, resolvedRole.name());
        response.put("temporaryPassword", tempPassword);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PatchMapping("/admin/officers/{id}/status")
    @Transactional
    public ResponseEntity<Map<String, Object>> toggleOfficerStatus(
            @PathVariable UUID id,
            @RequestBody Map<String, Object> payload,
            Authentication authentication) {
        User admin = requireAdmin(authentication);
        boolean enabled = Boolean.parseBoolean(String.valueOf(payload.getOrDefault("enabled", Boolean.TRUE)));
        User updated = enabled ? userService.enableUser(id) : userService.disableUser(id);

        List<UserRole> activeRoles = userRoleRepository.findByUser_IdAndActiveTrue(updated.getId());
        String roleName = activeRoles.isEmpty() ? RoleName.CASE_MANAGER.name()
                : activeRoles.get(0).getRole().getName().name();

        recordAudit(admin, "OFFICER_STATUS_CHANGED", "User", id.toString(),
                (enabled ? "Activated" : "Deactivated") + " officer " + updated.getUsername());
        return ResponseEntity.ok(toOfficerDto(updated, roleName));
    }

    @PutMapping("/admin/officers/{id}")
    @Transactional
    public ResponseEntity<Map<String, Object>> updateOfficer(
            @PathVariable UUID id,
            @RequestBody Map<String, String> payload,
            Authentication authentication) {
        User admin = requireAdmin(authentication);
        User officer = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Officer not found."));

        String firstName = payload.get("firstName");
        String lastName  = payload.get("lastName");
        String email     = payload.get("email");

        if (firstName != null && !firstName.isBlank()) {
            officer.setFirstName(firstName.trim());
        }
        if (lastName != null && !lastName.isBlank()) {
            officer.setLastName(lastName.trim());
        }
        if (email != null && !email.isBlank()) {
            String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
            boolean emailTaken = userRepository.existsByEmail(normalizedEmail)
                    && !officer.getEmail().equalsIgnoreCase(normalizedEmail);
            if (emailTaken) {
                throw new IllegalArgumentException("Email address is already in use.");
            }
            officer.setEmail(normalizedEmail);
        }

        // Update role if provided
        if (payload.get("role") != null && !payload.get("role").isBlank()) {
            RoleName newRoleName = resolveOfficerRoleName(payload.get("role"));
            Role newRole = roleRepository.findByName(newRoleName)
                    .orElseThrow(() -> new IllegalArgumentException("Role not found."));
            // Revoke existing officer roles
            List<UserRole> existing = userRoleRepository.findByUser_IdAndActiveTrue(id);
            for (UserRole ur : existing) {
                if (OFFICER_ROLE_NAMES.contains(ur.getRole().getName())) {
                    userRoleService.revokeRole(ur.getId(), admin.getId(), "Role updated by administrator");
                }
            }
            userRoleService.assignRole(id, newRole.getId(), admin.getId(), "Role updated by administrator");
        }

        User saved = userRepository.save(officer);
        List<UserRole> activeRoles = userRoleRepository.findByUser_IdAndActiveTrue(saved.getId());
        String roleName = activeRoles.isEmpty() ? RoleName.CASE_MANAGER.name()
                : activeRoles.get(0).getRole().getName().name();

        recordAudit(admin, "OFFICER_UPDATED", "User", id.toString(),
                "Updated officer account " + saved.getUsername());
        return ResponseEntity.ok(toOfficerDto(saved, roleName));
    }

    @DeleteMapping("/admin/officers/{id}")
    @Transactional
    public ResponseEntity<Map<String, Object>> deleteOfficer(
            @PathVariable UUID id,
            Authentication authentication) {
        User admin = requireAdmin(authentication);
        User officer = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Officer not found."));

        deleteUserAccount(
                officer,
                admin,
                "OFFICER_DELETED",
                "Deleted officer account " + officer.getUsername()
        );

        return ResponseEntity.ok(Map.of("message", "Officer account deleted successfully.", "id", id.toString()));
    }

    @GetMapping("/admin/users")
    public ResponseEntity<List<Map<String, Object>>> getUsers(Authentication authentication) {
        requireAdmin(authentication);
        List<User> allUsers = userRepository.findAll();
        List<Map<String, Object>> result = new ArrayList<>();
        for (User u : allUsers) {
            if ("uemssrs.system".equals(u.getUsername())) {
                continue;
            }
            List<UserRole> roles = userRoleRepository.findByUser_IdAndActiveTrue(u.getId());
            String primaryRole = roles.isEmpty() ? RoleName.REPORTER.name()
                    : roles.get(0).getRole().getName().name();
            result.add(toUserDto(u, primaryRole));
        }
        return ResponseEntity.ok(result);
    }

    @PostMapping("/admin/users")
    @Transactional
    public ResponseEntity<Map<String, Object>> createUser(
            @RequestBody Map<String, String> payload,
            Authentication authentication) {
        User admin = requireAdmin(authentication);
        User created = userService.registerUser(
                payload.get("username"),
                payload.get("firstName"),
                payload.get("lastName"),
                payload.get("email"),
                payload.get("password")
        );
        Role reporterRole = roleRepository.findByName(RoleName.REPORTER)
                .orElseThrow(() -> new IllegalStateException("REPORTER role missing."));
        userRoleService.assignRole(created.getId(), reporterRole.getId(), admin.getId(),
                "Registered by administrator");

        recordAudit(admin, "USER_CREATED", "User", created.getId().toString(),
                "Created user account " + created.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED).body(toUserDto(created, RoleName.REPORTER.name()));
    }

    @PatchMapping("/admin/users/{id}/status")
    @Transactional
    public ResponseEntity<Map<String, Object>> toggleUserStatus(
            @PathVariable UUID id,
            @RequestBody Map<String, Object> payload,
            Authentication authentication) {
        User admin = requireAdmin(authentication);
        boolean enabled = Boolean.parseBoolean(String.valueOf(payload.getOrDefault("enabled", Boolean.TRUE)));
        User updated = enabled ? userService.enableUser(id) : userService.disableUser(id);
        recordAudit(admin, "USER_STATUS_CHANGED", "User", id.toString(),
                (enabled ? "Activated" : "Deactivated") + " user " + updated.getUsername());
        return ResponseEntity.ok(toUserDto(updated, RoleName.REPORTER.name()));
    }

    @PutMapping("/admin/users/{id}")
    @Transactional
    public ResponseEntity<Map<String, Object>> updateUser(
            @PathVariable UUID id,
            @RequestBody Map<String, String> payload,
            Authentication authentication) {
        User admin = requireAdmin(authentication);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        if ("uemssrs.system".equals(user.getUsername())) {
            throw new AccessDeniedException("System account cannot be modified.");
        }

        String firstName = payload.get("firstName");
        String lastName  = payload.get("lastName");
        String email     = payload.get("email");

        if (firstName != null && !firstName.isBlank()) {
            user.setFirstName(firstName.trim());
        }
        if (lastName != null && !lastName.isBlank()) {
            user.setLastName(lastName.trim());
        }
        if (email != null && !email.isBlank()) {
            String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
            boolean emailTaken = userRepository.existsByEmail(normalizedEmail)
                    && !user.getEmail().equalsIgnoreCase(normalizedEmail);
            if (emailTaken) {
                throw new IllegalArgumentException("Email address is already in use.");
            }
            user.setEmail(normalizedEmail);
        }

        User saved = userRepository.save(user);
        recordAudit(admin, "USER_UPDATED", "User", id.toString(),
                "Updated user account " + saved.getUsername());
        return ResponseEntity.ok(toUserDto(saved, RoleName.REPORTER.name()));
    }

    @DeleteMapping("/admin/users/{id}")
    @Transactional
    public ResponseEntity<Map<String, Object>> deleteUser(
            @PathVariable UUID id,
            Authentication authentication) {
        User admin = requireAdmin(authentication);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        deleteUserAccount(
                user,
                admin,
                "USER_DELETED",
                "Deleted user account " + user.getUsername()
        );

        return ResponseEntity.ok(Map.of("message", "User account deleted successfully.", "id", id.toString()));
    }

    @GetMapping("/admin/roles")
    public ResponseEntity<List<Map<String, Object>>> getRoles(Authentication authentication) {
        requireAdmin(authentication);
        List<Role> roles = roleRepository.findAllByOrderByNameAsc();
        List<Map<String, Object>> list = new ArrayList<>();
        for (Role r : roles) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", r.getId());
            item.put("name", r.getName().name());
            item.put("description", r.getDescription());
            if (r.getPermissions() != null && !r.getPermissions().isBlank()) {
                item.put("permissions", Arrays.stream(r.getPermissions().split(","))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .toList());
            } else {
                item.put("permissions", defaultPermissionsFor(r.getName()));
            }
            list.add(item);
        }
        return ResponseEntity.ok(list);
    }

    @GetMapping("/admin/users/{userId}/roles")
    public ResponseEntity<List<UserRoleResponse>> getUserRoles(
            @PathVariable UUID userId,
            Authentication authentication) {
        requireAdmin(authentication);
        return ResponseEntity.ok(
                userRoleService.getActiveRolesForUser(userId).stream()
                        .map(userRoleMapper::toResponse)
                        .toList()
        );
    }

    @PostMapping("/admin/user-roles")
    @Transactional
    public ResponseEntity<UserRoleResponse> assignRole(
            @RequestBody Map<String, String> payload,
            Authentication authentication) {
        User admin = requireAdmin(authentication);
        UUID userId = UUID.fromString(payload.get("userId"));
        UUID roleId = UUID.fromString(payload.get("roleId"));
        UserRole assigned = userRoleService.assignRole(
                userId,
                roleId,
                admin.getId(),
                payload.get("assignmentReason")
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(userRoleMapper.toResponse(assigned));
    }

    @PostMapping("/admin/user-roles/{userRoleId}/revoke")
    @Transactional
    public ResponseEntity<UserRoleResponse> revokeRole(
            @PathVariable UUID userRoleId,
            @RequestBody Map<String, String> payload,
            Authentication authentication) {
        User admin = requireAdmin(authentication);
        UserRole revoked = userRoleService.revokeRole(
                userRoleId,
                admin.getId(),
                payload != null ? payload.get("revocationReason") : "Revoked by administrator"
        );
        return ResponseEntity.ok(userRoleMapper.toResponse(revoked));
    }

    @PutMapping("/admin/roles/{roleId}/permissions")
    @Transactional
    public ResponseEntity<Map<String, Object>> updateRolePermissions(
            @PathVariable String roleId,
            @RequestBody Map<String, List<String>> payload,
            Authentication authentication) {
        User admin = requireAdmin(authentication);
        Role role = resolveRole(roleId);
        List<String> permissions = payload != null && payload.get("permissions") != null
                ? payload.get("permissions")
                : List.of();
        role.setPermissions(String.join(",", permissions));
        roleRepository.save(role);

        recordAudit(admin, "ROLE_PERMISSIONS_UPDATED", "Role", role.getId().toString(),
                "Updated permissions for role " + role.getName());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", role.getId());
        result.put("name", role.getName().name());
        result.put("permissions", permissions);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/admin/audit-logs")
    public ResponseEntity<PageResponse<AuditEventResponse>> getAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            Authentication authentication) {
        requireAdmin(authentication);
        Page<AuditEventResponse> events = auditEventService
                .findAll(PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100)))
                .map(auditEventMapper::toResponse);
        return ResponseEntity.ok(new PageResponse<>(events));
    }

    @GetMapping("/admin/settings")
    public ResponseEntity<Map<String, Object>> getSettings(Authentication authentication) {
        requireAdmin(authentication);
        Map<String, Object> response = settingService.toFullResponse(settingService.getOrCreateSettings());
        response.put("smtpConfigured", emailNotificationService.isSmtpConfigured());
        return ResponseEntity.ok(response);
    }

    @PutMapping("/admin/settings")
    @Transactional
    public ResponseEntity<Map<String, Object>> updateSettings(
            @RequestBody Map<String, Object> payload,
            Authentication authentication) {
        User admin = requireAdmin(authentication);
        SystemSetting updated = settingService.updateSettings(payload);
        recordAudit(admin, "SYSTEM_SETTINGS_UPDATED", "SystemSetting", SystemSetting.DEFAULT_ID,
                "Updated Bahir Dar University UEMSSRS system settings");
        Map<String, Object> response = settingService.toFullResponse(updated);
        response.put("smtpConfigured", emailNotificationService.isSmtpConfigured());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/admin/settings/test-email")
    @Transactional
    public ResponseEntity<Map<String, Object>> sendTestEmail(
            @RequestBody Map<String, String> payload,
            Authentication authentication) {
        User admin = requireAdmin(authentication);
        String recipientEmail = payload != null && payload.get("recipientEmail") != null
                ? payload.get("recipientEmail").trim()
                : admin.getEmail();
        var log = emailNotificationService.sendTestEmail(recipientEmail);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("recipientEmail", log.getRecipientEmail());
        result.put("deliveryStatus", log.getDeliveryStatus());
        result.put("sent", "SENT".equals(log.getDeliveryStatus()));
        result.put("errorMessage", log.getErrorMessage());
        result.put("message", switch (log.getDeliveryStatus()) {
            case "SENT" -> "Test email sent successfully to " + log.getRecipientEmail() + ". Check your phone/inbox.";
            case "LOGGED_NO_SMTP" -> "SMTP is not configured yet. Save SMTP Host, Username, and Password first.";
            default -> "Failed to send test email: " + (log.getErrorMessage() != null ? log.getErrorMessage() : "Unknown SMTP error");
        });
        return ResponseEntity.ok(result);
    }

    private Role resolveRole(String idOrName) {
        try {
            UUID uuid = UUID.fromString(idOrName.trim());
            return roleRepository.findById(uuid)
                    .orElseThrow(() -> new IllegalArgumentException("Role not found."));
        } catch (IllegalArgumentException ignored) {
            RoleName name = RoleName.valueOf(idOrName.trim().toUpperCase(Locale.ROOT));
            return roleRepository.findByName(name)
                    .orElseThrow(() -> new IllegalArgumentException("Role not found."));
        }
    }

    private RoleName resolveOfficerRoleName(String raw) {
        if (raw == null || raw.isBlank()) {
            return RoleName.CASE_MANAGER;
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "SAFEGUARDING_OFFICER" -> RoleName.CASE_MANAGER;
            case "INVESTIGATION_OFFICER" -> RoleName.INVESTIGATOR;
            case "ETHICS_OFFICER" -> RoleName.INTAKE_OFFICER;
            default -> RoleName.valueOf(normalized);
        };
    }

    private Map<String, Object> toOfficerDto(User user, String roleName) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", user.getId());
        map.put("username", user.getUsername());
        map.put("firstName", user.getFirstName());
        map.put("lastName", user.getLastName());
        map.put("name", (user.getFirstName() + " " + user.getLastName()).trim());
        map.put("email", user.getEmail());
        map.put("enabled", user.isEnabled());
        map.put("role", roleName);
        map.put("cases", assignmentRepository.countByAssignedUser_IdAndActiveTrue(user.getId()));
        return map;
    }

    private Map<String, Object> toUserDto(User user, String roleName) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", user.getId());
        map.put("username", user.getUsername());
        map.put("firstName", user.getFirstName());
        map.put("lastName", user.getLastName());
        map.put("name", (user.getFirstName() + " " + user.getLastName()).trim());
        map.put("email", user.getEmail());
        map.put("enabled", user.isEnabled());
        map.put("role", roleName);
        map.put("createdAt", user.getCreatedAt());
        return map;
    }

    private List<String> defaultPermissionsFor(RoleName name) {
        return switch (name) {
            case SYSTEM_ADMINISTRATOR -> List.of(
                    "view_reports", "review_reports", "assign_cases", "manage_cases",
                    "view_evidence", "record_decision", "manage_users", "manage_officers",
                    "manage_roles", "view_audit_logs", "system_settings"
            );
            case CASE_MANAGER, INTAKE_OFFICER -> List.of(
                    "view_reports", "review_reports", "assign_cases", "manage_cases", "view_evidence"
            );
            case INVESTIGATOR -> List.of(
                    "view_reports", "manage_cases", "view_evidence", "record_decision"
            );
            case DECISION_AUTHORITY -> List.of(
                    "view_reports", "review_reports", "manage_cases", "view_evidence", "record_decision"
            );
            case AUDITOR -> List.of("view_reports", "view_audit_logs");
            case REPORTER -> List.of();
        };
    }

    private User requireAdmin(Authentication authentication) {
        User user = currentUserService.getRequiredUser(authentication);
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> RoleBasedAccess.SYSTEM_ADMINISTRATOR.equals(a.getAuthority()));
        if (!isAdmin) {
            throw new AccessDeniedException("Only system administrators can perform this action.");
        }
        return user;
    }

    private void deleteUserAccount(User target, User admin, String auditAction, String auditDetails) {
        if ("admin".equals(target.getUsername()) || "uemssrs.system".equals(target.getUsername())) {
            throw new IllegalArgumentException("This system account cannot be deleted.");
        }
        if (target.getId().equals(admin.getId())) {
            throw new IllegalArgumentException("You cannot delete your own account.");
        }

        UUID targetId = target.getId();
        User fallbackActor = userRepository.findByUsername("uemssrs.system")
                .filter(u -> !u.getId().equals(targetId))
                .orElse(admin);

        entityManager.flush();

        // Remove or reassign foreign-key references before deleting the user row.
        entityManager.createQuery("DELETE FROM UserRole ur WHERE ur.user.id = :userId")
                .setParameter("userId", targetId)
                .executeUpdate();
        entityManager.createQuery("UPDATE UserRole ur SET ur.assignedBy = :fallback WHERE ur.assignedBy.id = :userId")
                .setParameter("fallback", fallbackActor)
                .setParameter("userId", targetId)
                .executeUpdate();
        entityManager.createQuery("UPDATE UserRole ur SET ur.revokedBy = NULL WHERE ur.revokedBy.id = :userId")
                .setParameter("userId", targetId)
                .executeUpdate();

        entityManager.createQuery("DELETE FROM Notification n WHERE n.recipient.id = :userId")
                .setParameter("userId", targetId)
                .executeUpdate();

        entityManager.createQuery("UPDATE AuditEvent ae SET ae.user = NULL WHERE ae.user.id = :userId")
                .setParameter("userId", targetId)
                .executeUpdate();

        entityManager.createQuery("UPDATE Report r SET r.reporter = NULL WHERE r.reporter.id = :userId")
                .setParameter("userId", targetId)
                .executeUpdate();

        entityManager.createQuery("DELETE FROM CaseAssignment ca WHERE ca.assignedUser.id = :userId")
                .setParameter("userId", targetId)
                .executeUpdate();
        entityManager.createQuery("UPDATE CaseAssignment ca SET ca.assignedBy = :fallback WHERE ca.assignedBy.id = :userId")
                .setParameter("fallback", fallbackActor)
                .setParameter("userId", targetId)
                .executeUpdate();
        entityManager.createQuery("UPDATE CaseAssignment ca SET ca.endedBy = NULL WHERE ca.endedBy.id = :userId")
                .setParameter("userId", targetId)
                .executeUpdate();

        entityManager.createQuery("UPDATE Communication c SET c.sender = :fallback WHERE c.sender.id = :userId")
                .setParameter("fallback", fallbackActor)
                .setParameter("userId", targetId)
                .executeUpdate();
        entityManager.createQuery("UPDATE Communication c SET c.recipient = NULL WHERE c.recipient.id = :userId")
                .setParameter("userId", targetId)
                .executeUpdate();

        entityManager.createQuery("UPDATE CaseReport cr SET cr.linkedBy = :fallback WHERE cr.linkedBy.id = :userId")
                .setParameter("fallback", fallbackActor)
                .setParameter("userId", targetId)
                .executeUpdate();

        entityManager.createQuery("UPDATE CaseStatusHistory csh SET csh.changedBy = :fallback WHERE csh.changedBy.id = :userId")
                .setParameter("fallback", fallbackActor)
                .setParameter("userId", targetId)
                .executeUpdate();

        entityManager.createQuery("UPDATE Decision d SET d.decidedBy = :fallback WHERE d.decidedBy.id = :userId")
                .setParameter("fallback", fallbackActor)
                .setParameter("userId", targetId)
                .executeUpdate();

        entityManager.createQuery("UPDATE Evidence e SET e.uploadedBy = :fallback WHERE e.uploadedBy.id = :userId")
                .setParameter("fallback", fallbackActor)
                .setParameter("userId", targetId)
                .executeUpdate();

        entityManager.createQuery("UPDATE InvestigationActivity ia SET ia.performedBy = :fallback WHERE ia.performedBy.id = :userId")
                .setParameter("fallback", fallbackActor)
                .setParameter("userId", targetId)
                .executeUpdate();

        entityManager.createQuery("DELETE FROM User u WHERE u.id = :userId")
                .setParameter("userId", targetId)
                .executeUpdate();

        entityManager.clear();

        User actor = userRepository.findById(admin.getId()).orElse(null);
        recordAudit(actor, auditAction, "User", targetId.toString(), auditDetails);
    }

    private void recordAudit(User user, String action, String entityType, String entityId, String details) {
        AuditEvent event = new AuditEvent();
        event.setUser(user);
        event.setAction(action);
        event.setEntityType(entityType);
        event.setEntityId(entityId);
        event.setDetails(details);
        auditEventService.save(event);
    }
}
