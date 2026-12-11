package edu.university.uemssrs.security;

import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.repository.UserRepository;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

/**
 * Resolves the currently authenticated enabled user and their granted roles.
 */
@Service
public class CurrentUserService {

    private static final Set<String> STAFF_AUTHORITIES = Set.of(
            RoleBasedAccess.INTAKE_OFFICER,
            RoleBasedAccess.CASE_MANAGER,
            RoleBasedAccess.INVESTIGATOR,
            RoleBasedAccess.DECISION_AUTHORITY,
            RoleBasedAccess.SYSTEM_ADMINISTRATOR,
            RoleBasedAccess.AUDITOR
    );

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User getRequiredUser(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new IllegalStateException("An authenticated user is required.");
        }

        return userRepository
                .findByUsernameAndEnabledTrue(authentication.getName())
                .orElseThrow(() -> new IllegalStateException(
                        "Authenticated user account could not be found."
                ));
    }

    public boolean isStaff(Authentication authentication) {
        if (authentication == null) {
            return false;
        }

        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(STAFF_AUTHORITIES::contains);
    }

    public List<String> getRoleLabels(Authentication authentication) {
        if (authentication == null) {
            return List.of();
        }

        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(authority -> authority.startsWith("ROLE_")
                        ? authority.substring(5)
                        : authority)
                .sorted()
                .toList();
    }
}
