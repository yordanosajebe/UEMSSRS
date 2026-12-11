package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.Role;
import edu.university.uemssrs.entity.RoleName;
import edu.university.uemssrs.repository.RoleRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class RoleRepositoryTests {

    @Autowired
    private RoleRepository roleRepository;

    /**
     * Test 1: Verify that the REPORTER role exists.
     */
    @Test
    void shouldFindReporterRole() {

        Optional<Role> role =
                roleRepository.findByName(RoleName.REPORTER);

        assertTrue(
                role.isPresent(),
                "REPORTER role should exist in the database."
        );

        assertEquals(
                RoleName.REPORTER,
                role.get().getName()
        );
    }

    /**
     * Test 2: Verify role existence checking.
     */
    @Test
    void shouldConfirmReporterRoleExists() {

        boolean exists =
                roleRepository.existsByName(RoleName.REPORTER);

        assertTrue(
                exists,
                "RoleRepository should confirm that REPORTER exists."
        );
    }

    /**
     * Test 3: Verify retrieving all roles in alphabetical order.
     */
    @Test
    void shouldRetrieveAllRolesInAlphabeticalOrder() {

        List<Role> roles =
                roleRepository.findAllByOrderByNameAsc();

        assertNotNull(roles);

        assertFalse(
                roles.isEmpty(),
                "The role list should not be empty."
        );

        List<String> actualNames = roles.stream()
                .map(role -> role.getName().name())
                .toList();

        List<String> sortedNames = actualNames.stream()
                .sorted()
                .toList();

        assertEquals(
                sortedNames,
                actualNames,
                "Roles should be returned in alphabetical order."
        );
    }
}