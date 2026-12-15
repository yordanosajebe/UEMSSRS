package edu.university.uemssrs.controller.api;

import edu.university.uemssrs.dto.mapper.RoleMapper;
import edu.university.uemssrs.dto.mapper.UserMapper;
import edu.university.uemssrs.dto.mapper.UserRoleMapper;
import edu.university.uemssrs.dto.request.AssignRoleRequest;
import edu.university.uemssrs.dto.request.RevokeRoleRequest;
import edu.university.uemssrs.dto.response.PageResponse;
import edu.university.uemssrs.dto.response.RoleResponse;
import edu.university.uemssrs.dto.response.UserResponse;
import edu.university.uemssrs.dto.response.UserRoleResponse;
import edu.university.uemssrs.entity.NotificationType;
import edu.university.uemssrs.entity.Role;
import edu.university.uemssrs.entity.RoleName;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.entity.UserRole;
import edu.university.uemssrs.exception.ResourceNotFoundException;
import edu.university.uemssrs.security.ClientIpResolver;
import edu.university.uemssrs.security.CurrentUserService;
import edu.university.uemssrs.service.AuditEventService;
import edu.university.uemssrs.service.CaseAssignmentService;
import edu.university.uemssrs.service.NotificationService;
import edu.university.uemssrs.service.RoleService;
import edu.university.uemssrs.service.UserRoleService;
import edu.university.uemssrs.service.UserService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Restricted REST endpoints for user administration, officer role management,
 * and safeguarding officer directory lookup.
 */
@RestController
@RequestMapping("/api")
public class AdminUserApiController {

    private static final String SYSTEM_USERNAME = "uemssrs.system";
    private static final int MAX_PAGE_SIZE = 50;

    private final UserService userService;
    private final RoleService roleService;
    private final UserRoleService userRoleService;
    private final NotificationService notificationService;
    private final AuditEventService auditEventService;
    private final CurrentUserService currentUserService;
    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final UserRoleMapper userRoleMapper;
    private CaseAssignmentService caseAssignmentService;

    public AdminUserApiController(
            UserService userService,
            RoleService roleService,
            UserRoleService userRoleService,
            NotificationService notificationService,
            AuditEventService auditEventService,
            CurrentUserService currentUserService,
            UserMapper userMapper,
            RoleMapper roleMapper,
            UserRoleMapper userRoleMapper) {

        this.userService = userService;
        this.roleService = roleService;
        this.userRoleService = userRoleService;
        this.notificationService = notificationService;
        this.auditEventService = auditEventService;
        this.currentUserService = currentUserService;
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
    }

    @Autowired(required = false)
    public void setCaseAssignmentService(ObjectProvider<CaseAssignmentService> provider) {
        this.caseAssignmentService = provider == null ? null : provider.getIfAvailable();
    }

    @GetMapping("/admin/users")
    @PreAuthorize("hasRole('SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<PageResponse<UserResponse>> listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "createdAt")
        );
        Page<UserResponse> users = userService.getAllUsers(pageable).map(this::enrichUserResponse);
        return ResponseEntity.ok(new PageResponse<>(users));
    }

    @PostMapping("/admin/users")
    @PreAuthorize("hasRole('SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<UserResponse> createUser(
            @Valid @RequestBody AdminCreateUserRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        User admin = currentUserService.getRequiredUser(authentication);
        User created = userService.registerUser(
                request.username(),
                request.firstName(),
                request.lastName(),
                request.email(),
                request.password()
        );

        RoleName targetRoleName = resolveRoleName(request.role(), RoleName.REPORTER);
        Role role = roleService.findByName(targetRoleName)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + targetRoleName));
        userRoleService.assignRole(
                created.getId(),
                role.getId(),
                admin.getId(),
                "Provisioned via Administrator Portal"
        );

        auditEventService.recordEvent(
                admin,
                "USER_CREATED",
                "User",
                created.getId().toString(),
                "Administrator created user account " + created.getUsername() + " with role " + targetRoleName.name(),
                ClientIpResolver.resolve(httpRequest)
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(enrichUserResponse(created));
    }

    @PostMapping("/admin/officers")
    @PreAuthorize("hasRole('SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<UserResponse> createOfficer(
            @Valid @RequestBody AdminCreateUserRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        User admin = currentUserService.getRequiredUser(authentication);
        User created = userService.registerUser(
                request.username(),
                request.firstName(),
                request.lastName(),
                request.email(),
                request.password()
        );

        RoleName officerRoleName = resolveRoleName(request.role(), RoleName.INVESTIGATOR);
        Role role = roleService.findByName(officerRoleName)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + officerRoleName));
        userRoleService.assignRole(
                created.getId(),
                role.getId(),
                admin.getId(),
                "Provisioned as safeguarding officer via Administrator Portal"
        );

        auditEventService.recordEvent(
                admin,
                "OFFICER_CREATED",
                "User",
                created.getId().toString(),
                "Administrator created officer account " + created.getUsername() + " with role " + officerRoleName.name(),
                ClientIpResolver.resolve(httpRequest)
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(enrichUserResponse(created));
    }

    @GetMapping("/admin/roles")
    @PreAuthorize("hasRole('SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<List<RoleResponse>> listRoles() {
        List<RoleResponse> roles = roleService.getAllRoles().stream()
                .map(roleMapper::toResponse)
                .toList();
        return ResponseEntity.ok(roles);
    }

    @PutMapping("/admin/roles/{roleId}")
    @PreAuthorize("hasRole('SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<RoleResponse> updateRoleDescription(
            @PathVariable UUID roleId,
            @RequestBody Map<String, String> body,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        User admin = currentUserService.getRequiredUser(authentication);
        String description = body != null ? body.get("description") : null;
        var updated = roleService.updateRoleDescription(roleId, description);

        auditEventService.recordEvent(
                admin,
                "ROLE_UPDATED",
                "Role",
                updated.getId().toString(),
                "Updated description for role " + updated.getName().name(),
                ClientIpResolver.resolve(httpRequest)
        );
        return ResponseEntity.ok(roleMapper.toResponse(updated));
    }

    @GetMapping("/admin/users/{userId}/roles")
    @PreAuthorize("hasRole('SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<List<UserRoleResponse>> getUserRoles(@PathVariable UUID userId) {
        userService.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

        List<UserRoleResponse> roles = userRoleService.getUserRoleHistory(userId)
                .stream()
                .map(userRoleMapper::toResponse)
                .toList();
        return ResponseEntity.ok(roles);
    }

    @PostMapping("/admin/users/{userId}/roles")
    @PreAuthorize("hasRole('SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<UserRoleResponse> assignRole(
            @PathVariable UUID userId,
            @Valid @RequestBody AssignRoleRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        User admin = currentUserService.getRequiredUser(authentication);
        User targetUser = userService.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

        if (SYSTEM_USERNAME.equalsIgnoreCase(targetUser.getUsername())) {
            throw new IllegalArgumentException("Roles cannot be modified on the internal system account.");
        }

        UserRole assigned = userRoleService.assignRole(
                userId,
                request.getRoleId(),
                admin.getId(),
                request.getAssignmentReason()
        );

        auditEventService.recordEvent(
                admin,
                "USER_ROLE_ASSIGNED",
                "UserRole",
                assigned.getId().toString(),
                "Assigned role " + assigned.getRole().getName().name()
                        + " to user " + targetUser.getUsername()
                        + ". Reason: " + assigned.getAssignmentReason(),
                ClientIpResolver.resolve(httpRequest)
        );

        notificationService.createNotification(
                userId,
                "Role Assigned (" + assigned.getRole().getName().name() + ")",
                "You have been granted the " + assigned.getRole().getName().name() + " safeguarding role.",
                NotificationType.GENERAL
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(userRoleMapper.toResponse(assigned));
    }

    @PostMapping("/admin/user-roles/{userRoleId}/revoke")
    @PreAuthorize("hasRole('SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<UserRoleResponse> revokeRole(
            @PathVariable UUID userRoleId,
            @Valid @RequestBody RevokeRoleRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        User admin = currentUserService.getRequiredUser(authentication);
        UserRole revoked = userRoleService.revokeRole(
                userRoleId,
                admin.getId(),
                request.getRevocationReason()
        );

        auditEventService.recordEvent(
                admin,
                "USER_ROLE_REVOKED",
                "UserRole",
                revoked.getId().toString(),
                "Revoked role " + revoked.getRole().getName().name()
                        + " from user " + revoked.getUser().getUsername()
                        + ". Reason: " + revoked.getRevocationReason(),
                ClientIpResolver.resolve(httpRequest)
        );

        return ResponseEntity.ok(userRoleMapper.toResponse(revoked));
    }

    @PostMapping("/admin/users/{userId}/enable")
    @PreAuthorize("hasRole('SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<UserResponse> enableUser(
            @PathVariable UUID userId,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        User admin = currentUserService.getRequiredUser(authentication);
        User targetUser = userService.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

        if (SYSTEM_USERNAME.equalsIgnoreCase(targetUser.getUsername())) {
            throw new IllegalArgumentException("The internal system account must never be enabled.");
        }

        User updated = userService.enableUser(userId);
        auditEventService.recordEvent(
                admin,
                "USER_ENABLED",
                "User",
                updated.getId().toString(),
                "Enabled account for user: " + updated.getUsername(),
                ClientIpResolver.resolve(httpRequest)
        );

        return ResponseEntity.ok(userMapper.toResponse(updated));
    }

    @PostMapping("/admin/users/{userId}/disable")
    @PreAuthorize("hasRole('SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<UserResponse> disableUser(
            @PathVariable UUID userId,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        User admin = currentUserService.getRequiredUser(authentication);
        if (admin.getId().equals(userId)) {
            throw new IllegalArgumentException("Administrators cannot disable their own account.");
        }

        User updated = userService.disableUser(userId);
        auditEventService.recordEvent(
                admin,
                "USER_DISABLED",
                "User",
                updated.getId().toString(),
                "Disabled account for user: " + updated.getUsername(),
                ClientIpResolver.resolve(httpRequest)
        );

        return ResponseEntity.ok(userMapper.toResponse(updated));
    }

    @GetMapping("/officers")
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<List<UserResponse>> listSafeguardingOfficers(
            @RequestParam(required = false) RoleName role) {

        List<RoleName> targetRoles = role != null
                ? List.of(role)
                : List.of(
                        RoleName.INTAKE_OFFICER,
                        RoleName.CASE_MANAGER,
                        RoleName.INVESTIGATOR,
                        RoleName.DECISION_AUTHORITY
                );

        Map<UUID, User> distinctOfficers = new LinkedHashMap<>();
        for (RoleName roleName : targetRoles) {
            for (UserRole ur : userRoleService.getActiveUsersByRole(roleName)) {
                User user = ur.getUser();
                if (user != null) {
                    distinctOfficers.putIfAbsent(user.getId(), user);
                }
            }
        }

        return ResponseEntity.ok(distinctOfficers.values().stream().map(this::enrichUserResponse).toList());
    }

    private UserResponse enrichUserResponse(User user) {
        UserResponse response = userMapper.toResponse(user);
        if (response == null || user.getId() == null) {
            return response;
        }
        List<String> activeRoleNames = userRoleService.getActiveRolesForUser(user.getId()).stream()
                .map(ur -> ur.getRole() != null ? ur.getRole().getName().name() : null)
                .filter(name -> name != null && !name.isBlank())
                .toList();
        response.setRoles(activeRoleNames);
        if (!activeRoleNames.isEmpty()) {
            String primary = activeRoleNames.stream()
                    .filter(r -> !RoleName.REPORTER.name().equals(r))
                    .findFirst()
                    .orElse(activeRoleNames.getFirst());
            response.setRole(primary);
        }
        if (caseAssignmentService != null) {
            response.setCases(caseAssignmentService.countActiveAssignmentsByUser(user.getId()));
        }
        return response;
    }

    private RoleName resolveRoleName(String rawRole, RoleName defaultRole) {
        if (rawRole == null || rawRole.isBlank()) {
            return defaultRole;
        }
        String normalized = rawRole.trim().toUpperCase().replace("ROLE_", "");
        return switch (normalized) {
            case "SAFEGUARDING_OFFICER" -> RoleName.CASE_MANAGER;
            case "INVESTIGATION_OFFICER" -> RoleName.INVESTIGATOR;
            case "ETHICS_OFFICER" -> RoleName.DECISION_AUTHORITY;
            default -> RoleName.valueOf(normalized);
        };
    }

    public record AdminCreateUserRequest(
            @NotBlank(message = "Username is required.")
            @Size(min = 3, max = 50, message = "Username must be between 3 and 50 characters.")
            String username,
            @NotBlank(message = "First name is required.")
            @Size(max = 100)
            String firstName,
            @NotBlank(message = "Last name is required.")
            @Size(max = 100)
            String lastName,
            @NotBlank(message = "Email is required.")
            @Email(message = "Valid email address is required.")
            @Size(max = 150)
            String email,
            @NotBlank(message = "Password is required.")
            @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters.")
            String password,
            String role
    ) {
    }
}
