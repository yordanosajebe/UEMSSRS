package edu.university.uemssrs.service;

import edu.university.uemssrs.entity.Role;
import edu.university.uemssrs.entity.RoleName;
import edu.university.uemssrs.repository.RoleRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class RoleService {

    private final RoleRepository roleRepository;

    public RoleService(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    // Create a new role.
    public Role createRole(RoleName name, String description) {

        validateRoleName(name);

        if (roleRepository.existsByName(name)) {
            throw new IllegalArgumentException(
                    "This role already exists."
            );
        }

        Role role = new Role(
                name,
                description == null ? null : description.trim()
        );

        return roleRepository.save(role);
    }

    // Find a role by ID.
    @Transactional(readOnly = true)
    public Optional<Role> findById(UUID roleId) {

        validateRoleId(roleId);

        return roleRepository.findById(roleId);
    }

    // Find a role by its enum name.
    @Transactional(readOnly = true)
    public Optional<Role> findByName(RoleName name) {

        validateRoleName(name);

        return roleRepository.findByName(name);
    }

    // Retrieve all roles.
    @Transactional(readOnly = true)
    public List<Role> getAllRoles() {

        return roleRepository.findAllByOrderByNameAsc();
    }

    // Check whether a role exists.
    @Transactional(readOnly = true)
    public boolean roleExists(RoleName name) {

        validateRoleName(name);

        return roleRepository.existsByName(name);
    }

    // Update a role description.
    public Role updateRoleDescription(
            UUID roleId,
            String description
    ) {

        Role role = getRequiredRole(roleId);

        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException(
                    "Role description cannot be empty."
            );
        }

        role.setDescription(description.trim());

        return roleRepository.save(role);
    }

    // Delete a role.
    public void deleteRole(UUID roleId) {

        Role role = getRequiredRole(roleId);

        roleRepository.delete(role);
    }

    // Retrieve a role or throw an exception.
    private Role getRequiredRole(UUID roleId) {

        validateRoleId(roleId);

        return roleRepository.findById(roleId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Role was not found."
                        )
                );
    }

    // Validate role ID.
    private void validateRoleId(UUID roleId) {

        if (roleId == null) {
            throw new IllegalArgumentException(
                    "Role ID cannot be null."
            );
        }
    }

    // Validate role name.
    private void validateRoleName(RoleName name) {

        if (name == null) {
            throw new IllegalArgumentException(
                    "Role name is required."
            );
        }
    }
}