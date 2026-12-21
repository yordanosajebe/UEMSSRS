package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.Role;
import edu.university.uemssrs.entity.RoleName;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.entity.UserRole;

import edu.university.uemssrs.repository.RoleRepository;
import edu.university.uemssrs.repository.UserRepository;
import edu.university.uemssrs.repository.UserRoleRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class UserRoleRepositoryTests {

    @Autowired
    private UserRoleRepository userRoleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private EntityManager entityManager;

    private User userOne;
    private User userTwo;
    private User administrator;

    private Role auditorRole;
    private Role investigatorRole;

    private UserRole assignmentOne;
    private UserRole assignmentTwo;
    private UserRole assignmentThree;
    private UserRole assignmentFour;

    @BeforeEach
    void setUp() {

        String unique = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        // Create users
        userOne = createUser(
                "ur_user1_" + unique,
                "Role",
                "UserOne",
                "ur_user1_" + unique + "@example.com"
        );

        userTwo = createUser(
                "ur_user2_" + unique,
                "Role",
                "UserTwo",
                "ur_user2_" + unique + "@example.com"
        );

        administrator = createUser(
                "ur_admin_" + unique,
                "Role",
                "Administrator",
                "ur_admin_" + unique + "@example.com"
        );

        // Obtain roles, reusing existing database records if present
        auditorRole = getOrCreateRole(
                RoleName.AUDITOR,
                "Auditor role for repository testing."
        );

        investigatorRole = getOrCreateRole(
                RoleName.INVESTIGATOR,
                "Investigator role for repository testing."
        );

        // User One: active AUDITOR assignment
        assignmentOne = createAssignment(
                userOne,
                auditorRole,
                administrator,
                "Auditor assignment for user one."
        );

        // User One: INVESTIGATOR assignment, subsequently revoked
        assignmentTwo = createAssignment(
                userOne,
                investigatorRole,
                administrator,
                "Investigator assignment for user one."
        );

        assignmentTwo.revoke(
                administrator,
                "Assignment revoked for repository testing."
        );

        assignmentTwo = userRoleRepository.saveAndFlush(
                assignmentTwo
        );

        // User Two: active AUDITOR assignment
        assignmentThree = createAssignment(
                userTwo,
                auditorRole,
                administrator,
                "Auditor assignment for user two."
        );

        // User Two: active INVESTIGATOR assignment
        assignmentFour = createAssignment(
                userTwo,
                investigatorRole,
                userOne,
                "Investigator assignment granted by user one."
        );
    }

    private User createUser(
            String username,
            String firstName,
            String lastName,
            String email
    ) {

        User user = new User(
                username,
                firstName,
                lastName,
                email,
                "test-password-hash"
        );

        return userRepository.saveAndFlush(user);
    }

    private Role getOrCreateRole(
            RoleName roleName,
            String description
    ) {

        List<Role> existingRoles = entityManager.createQuery(
                        "SELECT r FROM Role r WHERE r.name = :roleName",
                        Role.class
                )
                .setParameter("roleName", roleName)
                .getResultList();

        if (!existingRoles.isEmpty()) {
            return existingRoles.get(0);
        }

        return roleRepository.saveAndFlush(
                new Role(roleName, description)
        );
    }

    private UserRole createAssignment(
            User user,
            Role role,
            User assignedBy,
            String reason
    ) {

        UserRole assignment = new UserRole();

        assignment.setUser(user);
        assignment.setRole(role);
        assignment.setAssignedBy(assignedBy);
        assignment.setAssignmentReason(reason);

        return userRoleRepository.saveAndFlush(assignment);
    }

    @Test
    void shouldFindAllRoleAssignmentsByUserId() {

        List<UserRole> assignments =
                userRoleRepository.findByUser_Id(
                        userOne.getId()
                );

        assertThat(assignments).hasSize(2);

        assertThat(assignments)
                .extracting(UserRole::getId)
                .containsExactlyInAnyOrder(
                        assignmentOne.getId(),
                        assignmentTwo.getId()
                );
    }

    @Test
    void shouldFindOnlyActiveRoleAssignmentsByUserId() {

        List<UserRole> assignments =
                userRoleRepository.findByUser_IdAndActiveTrue(
                        userOne.getId()
                );

        assertThat(assignments).hasSize(1);

        assertThat(assignments)
                .extracting(UserRole::getId)
                .containsExactly(assignmentOne.getId());

        assertThat(assignments)
                .allMatch(UserRole::isActive);
    }

    @Test
    void shouldFindUserRoleAssignmentsInDescendingDateOrder() {

        List<UserRole> assignments =
                userRoleRepository
                        .findByUser_IdOrderByAssignedAtDesc(
                                userOne.getId()
                        );

        assertThat(assignments).hasSize(2);

        assertThat(assignments)
                .extracting(UserRole::getAssignedAt)
                .isSortedAccordingTo(
                        Comparator.reverseOrder()
                );
    }

    @Test
    void shouldFindActiveUsersAssignedToRole() {

        List<UserRole> assignments =
                userRoleRepository
                        .findByRole_NameAndActiveTrue(
                                RoleName.AUDITOR
                        );

        assertThat(assignments).hasSize(2);

        assertThat(assignments)
                .extracting(UserRole::getId)
                .containsExactlyInAnyOrder(
                        assignmentOne.getId(),
                        assignmentThree.getId()
                );

        assertThat(assignments)
                .allMatch(UserRole::isActive);
    }

    @Test
    void shouldCheckWhetherUserHasSpecificActiveRole() {

        boolean hasAuditorRole =
                userRoleRepository
                        .existsByUser_IdAndRole_NameAndActiveTrue(
                                userOne.getId(),
                                RoleName.AUDITOR
                        );

        boolean hasActiveInvestigatorRole =
                userRoleRepository
                        .existsByUser_IdAndRole_NameAndActiveTrue(
                                userOne.getId(),
                                RoleName.INVESTIGATOR
                        );

        assertThat(hasAuditorRole).isTrue();
        assertThat(hasActiveInvestigatorRole).isFalse();
    }

    @Test
    void shouldFindSpecificActiveRoleAssignment() {

        var result =
                userRoleRepository
                        .findByUser_IdAndRole_NameAndActiveTrue(
                                userOne.getId(),
                                RoleName.AUDITOR
                        );

        assertThat(result).isPresent();

        assertThat(result.get().getId())
                .isEqualTo(assignmentOne.getId());

        assertThat(result.get().isActive()).isTrue();
    }

    @Test
    void shouldFindActiveAssignmentsMadeByAdministrator() {

        List<UserRole> assignments =
                userRoleRepository
                        .findByAssignedBy_IdAndActiveTrue(
                                administrator.getId()
                        );

        assertThat(assignments).hasSize(2);

        assertThat(assignments)
                .extracting(UserRole::getId)
                .containsExactlyInAnyOrder(
                        assignmentOne.getId(),
                        assignmentThree.getId()
                );

        assertThat(assignments)
                .allMatch(UserRole::isActive);
    }

    @Test
    void shouldFindCompleteUserRoleHistoryIncludingRevokedAssignments() {

        List<UserRole> assignments =
                userRoleRepository.findUserRoleHistory(
                        userOne.getId()
                );

        assertThat(assignments).hasSize(2);

        assertThat(assignments)
                .extracting(UserRole::getId)
                .containsExactlyInAnyOrder(
                        assignmentOne.getId(),
                        assignmentTwo.getId()
                );

        assertThat(assignments)
                .extracting(UserRole::isActive)
                .containsExactlyInAnyOrder(true, false);
    }

}