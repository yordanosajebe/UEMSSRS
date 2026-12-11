package edu.university.uemssrs.service;

import edu.university.uemssrs.dto.request.RegisterRequest;
import edu.university.uemssrs.entity.Role;
import edu.university.uemssrs.entity.RoleName;
import edu.university.uemssrs.entity.User;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class RegistrationService {

    private static final String SYSTEM_USERNAME = "uemssrs.system";

    private static final String SYSTEM_EMAIL =
            "system@uemssrs.internal";

    private static final String ASSIGNMENT_REASON =
            "Automatic assignment during public registration";

    private final UserService userService;
    private final RoleService roleService;
    private final UserRoleService userRoleService;

    public RegistrationService(
            UserService userService,
            RoleService roleService,
            UserRoleService userRoleService) {

        this.userService = userService;
        this.roleService = roleService;
        this.userRoleService = userRoleService;
    }

    // Register a new user and automatically assign REPORTER role.
    public User register(RegisterRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Registration request cannot be null."
            );
        }

        // Step 1: Create the new user.
        User newUser = userService.registerUser(
                request.getUsername(),
                request.getFirstName(),
                request.getLastName(),
                request.getEmail(),
                request.getPassword()
        );

        // Step 2: Retrieve the REPORTER role.
        Role reporterRole = roleService
                .findByName(RoleName.REPORTER)
                .orElseThrow(() -> new IllegalStateException(
                        "REPORTER role has not been initialized."
                ));

        // Step 3: Retrieve the internal SYSTEM account.
        User systemUser = userService
                .findByUsername(SYSTEM_USERNAME)
                .orElseThrow(() -> new IllegalStateException(
                        "SYSTEM account does not exist."
                ));

        // Step 4: Verify the SYSTEM account identity.
        if (!SYSTEM_EMAIL.equalsIgnoreCase(systemUser.getEmail())
                || systemUser.isEnabled()) {

            throw new IllegalStateException(
                    "SYSTEM account configuration is invalid."
            );
        }

        // Step 5: Automatically assign REPORTER to the new user.
        userRoleService.assignRole(
                newUser.getId(),
                reporterRole.getId(),
                systemUser.getId(),
                ASSIGNMENT_REASON
        );

        return newUser;
    }
}