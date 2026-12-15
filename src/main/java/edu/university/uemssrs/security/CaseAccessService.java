package edu.university.uemssrs.security;

import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.service.CaseAssignmentService;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.UUID;

/**
 * Enforces fine-grained officer access control and case-assignment isolation.
 */
@Service
public class CaseAccessService {

    private static final Set<String> GLOBAL_VIEW_ROLES = Set.of(
            RoleBasedAccess.INTAKE_OFFICER,
            RoleBasedAccess.CASE_MANAGER,
            RoleBasedAccess.DECISION_AUTHORITY,
            RoleBasedAccess.SYSTEM_ADMINISTRATOR,
            RoleBasedAccess.AUDITOR
    );

    private static final Set<String> CASE_HANDLER_ROLES = Set.of(
            RoleBasedAccess.INTAKE_OFFICER,
            RoleBasedAccess.CASE_MANAGER,
            RoleBasedAccess.DECISION_AUTHORITY,
            RoleBasedAccess.SYSTEM_ADMINISTRATOR
    );

    private static final Set<String> CASE_MANAGEMENT_ROLES = Set.of(
            RoleBasedAccess.CASE_MANAGER,
            RoleBasedAccess.SYSTEM_ADMINISTRATOR
    );

    private final CaseAssignmentService caseAssignmentService;

    public CaseAccessService(CaseAssignmentService caseAssignmentService) {
        this.caseAssignmentService = caseAssignmentService;
    }

    public boolean hasAnyAuthority(Authentication authentication, Set<String> targetAuthorities) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(targetAuthorities::contains);
    }

    public boolean isGlobalCaseViewer(Authentication authentication) {
        return hasAnyAuthority(authentication, GLOBAL_VIEW_ROLES);
    }

    public boolean isGlobalCaseHandler(Authentication authentication) {
        return hasAnyAuthority(authentication, CASE_HANDLER_ROLES);
    }

    public boolean isCaseManagerOrAdmin(Authentication authentication) {
        return hasAnyAuthority(authentication, CASE_MANAGEMENT_ROLES);
    }

    public boolean isInvestigatorOnly(Authentication authentication) {
        return hasAnyAuthority(authentication, Set.of(RoleBasedAccess.INVESTIGATOR))
                && !isGlobalCaseViewer(authentication);
    }

    public void requireCaseReadAccess(UUID caseId, User currentUser, Authentication authentication) {
        if (isGlobalCaseViewer(authentication)) {
            return;
        }
        if (hasAnyAuthority(authentication, Set.of(RoleBasedAccess.INVESTIGATOR))
                && caseAssignmentService.isUserAssignedToCase(caseId, currentUser.getId())) {
            return;
        }
        throw new AccessDeniedException("You are not authorized to access this safeguarding case.");
    }

    public void requireCaseEvidenceDownloadAccess(UUID caseId, User currentUser, Authentication authentication) {
        if (isGlobalCaseHandler(authentication)) {
            return;
        }
        if (hasAnyAuthority(authentication, Set.of(RoleBasedAccess.INVESTIGATOR))
                && caseAssignmentService.isUserAssignedToCase(caseId, currentUser.getId())) {
            return;
        }
        throw new AccessDeniedException("You are not authorized to download evidence for this case.");
    }

    public void requireCaseInvestigationWriteAccess(UUID caseId, User currentUser, Authentication authentication) {
        if (isCaseManagerOrAdmin(authentication)) {
            return;
        }
        if (hasAnyAuthority(authentication, Set.of(RoleBasedAccess.INVESTIGATOR))
                && caseAssignmentService.isUserAssignedToCase(caseId, currentUser.getId())) {
            return;
        }
        throw new AccessDeniedException("You are not authorized to record investigation updates for this case.");
    }

    public void requireCaseCommunicationAccess(UUID caseId, User currentUser, Authentication authentication) {
        if (isGlobalCaseHandler(authentication)) {
            return;
        }
        if (hasAnyAuthority(authentication, Set.of(RoleBasedAccess.INVESTIGATOR))
                && caseAssignmentService.isUserAssignedToCase(caseId, currentUser.getId())) {
            return;
        }
        throw new AccessDeniedException("You are not authorized to participate in communications for this case.");
    }
}
