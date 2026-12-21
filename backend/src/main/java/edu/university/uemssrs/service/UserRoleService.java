
        package edu.university.uemssrs.service;

import edu.university.uemssrs.entity.Role;
import edu.university.uemssrs.entity.RoleName;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.entity.UserRole;
import edu.university.uemssrs.repository.RoleRepository;
import edu.university.uemssrs.repository.UserRepository;
import edu.university.uemssrs.repository.UserRoleRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class UserRoleService {

    private static final int MAX_REASON_LENGTH = 500;

    private final UserRoleRepository userRoleRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    public UserRoleService(
            UserRoleRepository userRoleRepository,
            UserRepository userRepository,
            RoleRepository roleRepository) {

        this.userRoleRepository = userRoleRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
    }

    // Assign a role to a user.
    public UserRole assignRole(
            UUID userId,
            UUID roleId,
            UUID assignedById,
            String reason) {

        validateId(userId, "User ID");
        validateId(roleId, "Role ID");
        validateId(assignedById, "Assigning user ID");

        String normalizedReason = normalizeOptionalReason(reason);

        User user = getRequiredUser(userId);
        Role role = getRequiredRole(roleId);
        User assignedBy = getRequiredUser(assignedById);

        if (userRoleRepository.existsByUser_IdAndRole_NameAndActiveTrue(
                userId, role.getName())) {

            throw new IllegalStateException(
                    "This user already has this active role."
            );
        }

        UserRole userRole = new UserRole();

        userRole.setUser(user);
        userRole.setRole(role);
        userRole.setAssignedBy(assignedBy);
        userRole.setAssignmentReason(normalizedReason);

        return userRoleRepository.save(userRole);
    }

    // Revoke an existing role assignment.
    public UserRole revokeRole(
            UUID userRoleId,
            UUID revokedById,
            String reason) {

        validateId(userRoleId, "User role ID");
        validateId(revokedById, "Revoking user ID");

        String normalizedReason = normalizeRequiredReason(
                reason,
                "Revocation reason"
        );

        UserRole userRole = getRequiredUserRole(userRoleId);
        User revokedBy = getRequiredUser(revokedById);

        userRole.revoke(revokedBy, normalizedReason);

        return userRoleRepository.save(userRole);
    }

    // Find an assignment by its ID.
    @Transactional(readOnly = true)
    public UserRole findById(UUID userRoleId) {

        validateId(userRoleId, "User role ID");

        return getRequiredUserRole(userRoleId);
    }

    // Get all role assignments for a user.
    @Transactional(readOnly = true)
    public List<UserRole> getUserRoleHistory(UUID userId) {

        validateId(userId, "User ID");

        return userRoleRepository
                .findByUser_IdOrderByAssignedAtDesc(userId);
    }

    // Get active role assignments for a user.
    @Transactional(readOnly = true)
    public List<UserRole> getActiveRolesForUser(UUID userId) {

        validateId(userId, "User ID");

        return userRoleRepository
                .findByUser_IdAndActiveTrue(userId);
    }

    // Get active assignments for a particular role.
    @Transactional(readOnly = true)
    public List<UserRole> getActiveUsersByRole(RoleName roleName) {

        validateRoleName(roleName);

        return userRoleRepository
                .findByRole_NameAndActiveTrue(roleName);
    }

    // Get active assignments made by a particular user.
    @Transactional(readOnly = true)
    public List<UserRole> getAssignmentsMadeBy(UUID assignedById) {

        validateId(assignedById, "Assigning user ID");

        return userRoleRepository
                .findByAssignedBy_IdAndActiveTrue(assignedById);
    }

    // Check whether a user currently has a role.
    @Transactional(readOnly = true)
    public boolean userHasRole(
            UUID userId,
            RoleName roleName) {

        validateId(userId, "User ID");
        validateRoleName(roleName);

        return userRoleRepository
                .existsByUser_IdAndRole_NameAndActiveTrue(
                        userId,
                        roleName
                );
    }

    // Get paginated role assignment history.
    @Transactional(readOnly = true)
    public Page<UserRole> getAllRoleAssignments(Pageable pageable) {

        if (pageable == null) {
            throw new IllegalArgumentException(
                    "Pagination information cannot be null."
            );
        }

        return userRoleRepository.findAll(pageable);
    }

    // Retrieve a required user.
    private User getRequiredUser(UUID userId) {

        validateId(userId, "User ID");

        return userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "User account was not found."
                        )
                );
    }

    // Retrieve a required role.
    private Role getRequiredRole(UUID roleId) {

        validateId(roleId, "Role ID");

        return roleRepository.findById(roleId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Role was not found."
                        )
                );
    }

    // Retrieve a required user-role assignment.
    private UserRole getRequiredUserRole(UUID userRoleId) {

        validateId(userRoleId, "User role ID");

        return userRoleRepository.findById(userRoleId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Role assignment was not found."
                        )
                );
    }

    // Normalize an optional assignment reason.
    private String normalizeOptionalReason(String reason) {

        if (reason == null || reason.isBlank()) {
            return null;
        }

        String normalizedReason = reason.trim();

        if (normalizedReason.length() > MAX_REASON_LENGTH) {
            throw new IllegalArgumentException(
                    "Assignment reason cannot exceed 500 characters."
            );
        }

        return normalizedReason;
    }

    // Normalize and validate a required reason.
    private String normalizeRequiredReason(
            String reason,
            String fieldName) {

        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " is required."
            );
        }

        String normalizedReason = reason.trim();

        if (normalizedReason.length() > MAX_REASON_LENGTH) {
            throw new IllegalArgumentException(
                    fieldName + " cannot exceed 500 characters."
            );
        }

        return normalizedReason;
    }

    // Validate role name.
    private void validateRoleName(RoleName roleName) {

        if (roleName == null) {
            throw new IllegalArgumentException(
                    "Role name cannot be null."
            );
        }
    }

    // Validate UUID input.
    private void validateId(UUID id, String fieldName) {

        if (id == null) {
            throw new IllegalArgumentException(
                    fieldName + " cannot be null."
            );
        }
    }
}
