package edu.university.uemssrs.controller.api;

import edu.university.uemssrs.dto.mapper.CaseAssignmentMapper;
import edu.university.uemssrs.dto.request.AssignCaseRequest;
import edu.university.uemssrs.dto.request.EndCaseAssignmentRequest;
import edu.university.uemssrs.dto.response.CaseAssignmentResponse;
import edu.university.uemssrs.entity.CaseAssignment;
import edu.university.uemssrs.entity.NotificationType;
import edu.university.uemssrs.entity.Role;
import edu.university.uemssrs.entity.RoleName;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.entity.UserRole;
import edu.university.uemssrs.security.CaseAccessService;
import edu.university.uemssrs.security.ClientIpResolver;
import edu.university.uemssrs.security.CurrentUserService;
import edu.university.uemssrs.service.AuditEventService;
import edu.university.uemssrs.service.CaseAssignmentService;
import edu.university.uemssrs.service.NotificationService;
import edu.university.uemssrs.service.RoleService;
import edu.university.uemssrs.service.UserRoleService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Restricted REST endpoints for safeguarding case officer assignments.
 */
@RestController
@RequestMapping("/api")
public class CaseAssignmentApiController {

    private final CaseAssignmentService caseAssignmentService;
    private final NotificationService notificationService;
    private final AuditEventService auditEventService;
    private final CurrentUserService currentUserService;
    private final CaseAccessService caseAccessService;
    private final CaseAssignmentMapper caseAssignmentMapper;
    private UserRoleService userRoleService;
    private RoleService roleService;

    public CaseAssignmentApiController(
            CaseAssignmentService caseAssignmentService,
            NotificationService notificationService,
            AuditEventService auditEventService,
            CurrentUserService currentUserService,
            CaseAccessService caseAccessService,
            CaseAssignmentMapper caseAssignmentMapper) {

        this.caseAssignmentService = caseAssignmentService;
        this.notificationService = notificationService;
        this.auditEventService = auditEventService;
        this.currentUserService = currentUserService;
        this.caseAccessService = caseAccessService;
        this.caseAssignmentMapper = caseAssignmentMapper;
    }

    @Autowired(required = false)
    public void setRoleResolvers(
            ObjectProvider<UserRoleService> userRoleServiceProvider,
            ObjectProvider<RoleService> roleServiceProvider) {
        this.userRoleService = userRoleServiceProvider == null ? null : userRoleServiceProvider.getIfAvailable();
        this.roleService = roleServiceProvider == null ? null : roleServiceProvider.getIfAvailable();
    }

    @GetMapping("/cases/{caseId}/assignments")
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'INVESTIGATOR', 'DECISION_AUTHORITY', 'SYSTEM_ADMINISTRATOR', 'AUDITOR')")
    public ResponseEntity<List<CaseAssignmentResponse>> getCaseAssignments(
            @PathVariable UUID caseId,
            @RequestParam(defaultValue = "false") boolean activeOnly,
            Authentication authentication) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        caseAccessService.requireCaseReadAccess(caseId, currentUser, authentication);

        List<CaseAssignment> assignments = activeOnly
                ? caseAssignmentService.getActiveAssignmentsByCase(caseId)
                : caseAssignmentService.getAssignmentsByCase(caseId);

        return ResponseEntity.ok(assignments.stream().map(caseAssignmentMapper::toResponse).toList());
    }

    @PostMapping("/cases/{caseId}/assignments")
    @PreAuthorize("hasAnyRole('CASE_MANAGER', 'SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<CaseAssignmentResponse> assignCase(
            @PathVariable UUID caseId,
            @Valid @RequestBody AssignCaseRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        User manager = currentUserService.getRequiredUser(authentication);
        String notes = (request.getAssignmentNotes() != null && !request.getAssignmentNotes().isBlank())
                ? request.getAssignmentNotes()
                : request.getAssignmentReason();
        UUID roleId = request.getRoleId();
        if (roleId == null) {
            roleId = resolveDefaultAssignmentRoleId(request.getAssignedUserId());
        }

        CaseAssignment created = caseAssignmentService.assignCase(
                caseId,
                request.getAssignedUserId(),
                manager.getId(),
                roleId,
                notes
        );

        auditEventService.recordEvent(
                manager,
                "CASE_ASSIGNED",
                "CaseAssignment",
                created.getId().toString(),
                "Assigned user " + created.getAssignedUser().getUsername()
                        + " as " + created.getRole().getName().name()
                        + " to case " + created.getSafeguardingCase().getCaseReference(),
                ClientIpResolver.resolve(httpRequest)
        );

        notificationService.createNotification(
                created.getAssignedUser().getId(),
                "Case Assignment (" + created.getSafeguardingCase().getCaseReference() + ")",
                "You have been assigned to safeguarding case "
                        + created.getSafeguardingCase().getCaseReference()
                        + " under role " + created.getRole().getName().name() + ".",
                NotificationType.CASE_ASSIGNED
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(caseAssignmentMapper.toResponse(created));
    }

    @PostMapping("/cases/{caseId}/assignments/{assignmentId}/end")
    @PreAuthorize("hasAnyRole('CASE_MANAGER', 'SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<CaseAssignmentResponse> endAssignment(
            @PathVariable UUID caseId,
            @PathVariable UUID assignmentId,
            @Valid @RequestBody EndCaseAssignmentRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        User manager = currentUserService.getRequiredUser(authentication);
        CaseAssignment existing = caseAssignmentService.findById(assignmentId);
        if (!existing.getSafeguardingCase().getId().equals(caseId)) {
            throw new IllegalArgumentException("Assignment does not belong to the specified case.");
        }

        CaseAssignment ended = caseAssignmentService.endAssignment(
                assignmentId,
                manager.getId(),
                request.getReason()
        );

        auditEventService.recordEvent(
                manager,
                "CASE_ASSIGNMENT_ENDED",
                "CaseAssignment",
                ended.getId().toString(),
                "Ended assignment for user " + ended.getAssignedUser().getUsername()
                        + " on case " + ended.getSafeguardingCase().getCaseReference()
                        + ". Reason: " + ended.getEndReason(),
                ClientIpResolver.resolve(httpRequest)
        );

        return ResponseEntity.ok(caseAssignmentMapper.toResponse(ended));
    }

    @GetMapping("/assignments/my")
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'INVESTIGATOR', 'DECISION_AUTHORITY', 'SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<List<CaseAssignmentResponse>> getMyActiveAssignments(Authentication authentication) {
        User officer = currentUserService.getRequiredUser(authentication);
        List<CaseAssignmentResponse> assignments = caseAssignmentService
                .getActiveAssignmentsByUser(officer.getId())
                .stream()
                .map(caseAssignmentMapper::toResponse)
                .toList();
        return ResponseEntity.ok(assignments);
    }

    private UUID resolveDefaultAssignmentRoleId(UUID assignedUserId) {
        if (userRoleService != null && assignedUserId != null) {
            List<UserRole> activeRoles = userRoleService.getActiveRolesForUser(assignedUserId);
            for (UserRole ur : activeRoles) {
                if (ur.getRole() != null && ur.getRole().getName() != RoleName.REPORTER) {
                    return ur.getRole().getId();
                }
            }
            if (!activeRoles.isEmpty() && activeRoles.getFirst().getRole() != null) {
                return activeRoles.getFirst().getRole().getId();
            }
        }
        if (roleService != null) {
            return roleService.findByName(RoleName.INVESTIGATOR)
                    .or(() -> roleService.findByName(RoleName.CASE_MANAGER))
                    .map(Role::getId)
                    .orElse(null);
        }
        return null;
    }
}
