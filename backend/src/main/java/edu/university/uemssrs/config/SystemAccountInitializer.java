package edu.university.uemssrs.config;

import edu.university.uemssrs.entity.CaseCategory;
import edu.university.uemssrs.entity.Role;
import edu.university.uemssrs.entity.RoleName;
import edu.university.uemssrs.entity.SystemSetting;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.entity.UserRole;
import edu.university.uemssrs.repository.CaseCategoryRepository;
import edu.university.uemssrs.repository.RoleRepository;
import edu.university.uemssrs.repository.SystemSettingRepository;
import edu.university.uemssrs.repository.UserRepository;
import edu.university.uemssrs.repository.UserRoleRepository;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Seeds required roles, the internal non-interactive SYSTEM account,
 * and default safeguarding report categories on application startup.
 */
@Component
public class SystemAccountInitializer implements CommandLineRunner {

    private static final String SYSTEM_USERNAME = "uemssrs.system";
    private static final String SYSTEM_EMAIL = "system@uemssrs.internal";
    private static final String SYSTEM_FIRST_NAME = "UEMSSRS";
    private static final String SYSTEM_LAST_NAME = "System";
    private static final int PASSWORD_RANDOM_BYTES = 48;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private static final Map<RoleName, String> DEFAULT_ROLE_DESCRIPTIONS = Map.of(
            RoleName.REPORTER, "Default role for registered report submitters.",
            RoleName.INTAKE_OFFICER, "Reviews incoming reports and performs initial triage.",
            RoleName.CASE_MANAGER, "Coordinates active safeguarding cases and assignments.",
            RoleName.INVESTIGATOR, "Conducts investigations and records findings and evidence.",
            RoleName.DECISION_AUTHORITY, "Reviews investigation outcomes and records formal decisions.",
            RoleName.SYSTEM_ADMINISTRATOR, "Manages users, roles, and platform configuration.",
            RoleName.AUDITOR, "Reviews audit logs and institutional compliance records."
    );

    private static final List<CategorySeed> DEFAULT_CATEGORIES = List.of(
            new CategorySeed("Academic Integrity",
                    "Plagiarism, examination misconduct, research fabrication, or academic dishonesty."),
            new CategorySeed("Harassment and Discrimination",
                    "Bullying, harassment, discrimination, or abusive conduct within the university community."),
            new CategorySeed("Safeguarding and Welfare",
                    "Concerns affecting student or staff safety, wellbeing, or duty of care."),
            new CategorySeed("Financial or Procurement Misconduct",
                    "Suspected fraud, misuse of university funds, bribery, or improper procurement."),
            new CategorySeed("Conflict of Interest",
                    "Undisclosed conflicts of interest affecting university decisions or assessments."),
            new CategorySeed("Health and Safety",
                    "Unsafe campus conditions, laboratory hazards, or regulatory compliance failures."),
            new CategorySeed("Other Ethical Concern",
                    "Other ethics, governance, or policy violations not listed above.")
    );

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final CaseCategoryRepository caseCategoryRepository;
    private final SystemSettingRepository systemSettingRepository;
    private final PasswordEncoder passwordEncoder;

    public SystemAccountInitializer(
            UserRepository userRepository,
            RoleRepository roleRepository,
            UserRoleRepository userRoleRepository,
            CaseCategoryRepository caseCategoryRepository,
            SystemSettingRepository systemSettingRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
        this.caseCategoryRepository = caseCategoryRepository;
        this.systemSettingRepository = systemSettingRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        initializeRoles();
        initializeSystemAccount();
        initializeDefaultSettings();
        initializeDefaultCategories();
        initializeStarterStaffAccounts();
    }

    private void initializeRoles() {
        for (RoleName roleName : RoleName.values()) {
            if (roleRepository.findByName(roleName).isEmpty()) {
                String description = DEFAULT_ROLE_DESCRIPTIONS.getOrDefault(
                        roleName,
                        "System role: " + roleName.name()
                );
                roleRepository.save(new Role(roleName, description));
            }
        }
    }

    private void initializeSystemAccount() {
        Optional<User> usernameMatch = userRepository.findByUsername(SYSTEM_USERNAME);
        Optional<User> emailMatch = userRepository.findByEmail(SYSTEM_EMAIL);

        validateSystemAccountIdentity(usernameMatch, emailMatch);

        if (usernameMatch.isPresent()) {
            User systemUser = usernameMatch.get();
            if (systemUser.isEnabled()) {
                systemUser.setEnabled(false);
                userRepository.save(systemUser);
            }
            return;
        }

        createSystemAccount();
    }

    private void initializeDefaultSettings() {
        if (!systemSettingRepository.existsById(SystemSetting.DEFAULT_ID)) {
            systemSettingRepository.save(new SystemSetting());
        }
    }

    private void initializeStarterStaffAccounts() {
        User systemActor = userRepository.findByUsername(SYSTEM_USERNAME).orElse(null);

        seedStaffUserIfMissing(
                "admin",
                "Bahir Dar",
                "Administrator",
                "admin@bdu.edu.et",
                "BduAdmin@2026!",
                List.of(RoleName.SYSTEM_ADMINISTRATOR),
                systemActor
        );

        seedStaffUserIfMissing(
                "officer",
                "Abebe",
                "Tadesse",
                "officer@bdu.edu.et",
                "BduOfficer@2026!",
                List.of(RoleName.CASE_MANAGER, RoleName.INVESTIGATOR),
                systemActor
        );

        seedStaffUserIfMissing(
                "ethics.officer",
                "Mekdes",
                "Alemu",
                "ethics@bdu.edu.et",
                "BduEthics@2026!",
                List.of(RoleName.INTAKE_OFFICER, RoleName.DECISION_AUTHORITY),
                systemActor
        );
    }

    private void seedStaffUserIfMissing(
            String username,
            String firstName,
            String lastName,
            String email,
            String rawPassword,
            List<RoleName> roleNames,
            User assignedBy) {

        if (userRepository.existsByUsername(username) || userRepository.existsByEmail(email)) {
            return;
        }

        User user = new User(
                username,
                firstName,
                lastName,
                email,
                passwordEncoder.encode(rawPassword)
        );
        user.setEnabled(true);
        User savedUser = userRepository.save(user);
        User assigner = assignedBy != null ? assignedBy : savedUser;

        for (RoleName roleName : roleNames) {
            roleRepository.findByName(roleName).ifPresent(role -> {
                UserRole userRole = new UserRole();
                userRole.setUser(savedUser);
                userRole.setRole(role);
                userRole.setAssignedBy(assigner);
                userRole.setAssignmentReason("Initial Bahir Dar University UEMSSRS account setup");
                userRoleRepository.save(userRole);
            });
        }
    }

    private void initializeDefaultCategories() {
        if (caseCategoryRepository.count() > 0) {
            return;
        }

        for (CategorySeed seed : DEFAULT_CATEGORIES) {
            CaseCategory category = new CaseCategory();
            category.setName(seed.name());
            category.setDescription(seed.description());
            category.setActive(true);
            caseCategoryRepository.save(category);
        }
    }

    private void validateSystemAccountIdentity(
            Optional<User> usernameMatch,
            Optional<User> emailMatch) {

        if (usernameMatch.isEmpty() && emailMatch.isEmpty()) {
            return;
        }

        if (usernameMatch.isEmpty() || emailMatch.isEmpty()) {
            throw new IllegalStateException(
                    "SYSTEM account identity conflict. Check the reserved username and email."
            );
        }

        boolean sameAccount = Objects.equals(
                usernameMatch.get().getId(),
                emailMatch.get().getId()
        );

        if (!sameAccount) {
            throw new IllegalStateException(
                    "SYSTEM account identity conflict. The reserved username and email belong to different accounts."
            );
        }
    }

    private void createSystemAccount() {
        String encodedPassword = passwordEncoder.encode(generateSecurePassword());

        User systemUser = new User(
                SYSTEM_USERNAME,
                SYSTEM_FIRST_NAME,
                SYSTEM_LAST_NAME,
                SYSTEM_EMAIL,
                encodedPassword
        );
        // SYSTEM accounts must never be enabled for interactive login.
        systemUser.setEnabled(false);

        userRepository.save(systemUser);
    }

    private String generateSecurePassword() {
        byte[] randomBytes = new byte[PASSWORD_RANDOM_BYTES];
        SECURE_RANDOM.nextBytes(randomBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
    }

    private record CategorySeed(String name, String description) {
    }
}
