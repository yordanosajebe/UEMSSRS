package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class UserRepositoryTests {

    @Autowired
    private UserRepository userRepository;

    // Test 1: Find a user by username
    @Test
    void shouldFindUserByUsername() {
        Optional<User> user =
                userRepository.findByUsername("uemssrs.system");

        assertTrue(user.isPresent(),
                "A user with username uemssrs.system should exist.");

        assertEquals("uemssrs.system",
                user.get().getUsername());
    }

    // Test 2: Find a user by email
    @Test
    void shouldFindUserByEmail() {
        Optional<User> user =
                userRepository.findByUsername("uemssrs.system");

        assertTrue(user.isPresent(),
                "The system account should exist.");

        String email = user.get().getEmail();

        assertNotNull(email,
                "The system account should have an email.");

        Optional<User> foundUser =
                userRepository.findByEmail(email);

        assertTrue(foundUser.isPresent(),
                "The user should be searchable by email.");

        assertEquals(email, foundUser.get().getEmail());
    }

    // Test 3: Check whether a username exists
    @Test
    void shouldConfirmUsernameExists() {
        assertTrue(
                userRepository.existsByUsername("uemssrs.system"),
                "The system username should exist."
        );
    }

    // Test 4: Check whether an email exists
    @Test
    void shouldConfirmEmailExists() {
        User systemUser = userRepository
                .findByUsername("uemssrs.system")
                .orElseThrow(() ->
                        new AssertionError("System account not found."));

        assertTrue(
                userRepository.existsByEmail(systemUser.getEmail()),
                "The system account email should exist."
        );
    }

    // Test 5: Find an enabled user by username
    @Test
    void shouldFindEnabledUserByUsername() {
        Optional<User> user =
                userRepository.findByUsernameAndEnabledTrue(
                        "uemssrs.system"
                );

        assertTrue(user.isEmpty(),
                "The disabled system account should not be returned " +
                        "by the enabled-user query.");
    }

    // Test 6: Find an enabled user by email
    @Test
    void shouldNotFindDisabledUserByEmail() {
        User systemUser = userRepository
                .findByUsername("uemssrs.system")
                .orElseThrow(() ->
                        new AssertionError("System account not found."));

        Optional<User> user =
                userRepository.findByEmailAndEnabledTrue(
                        systemUser.getEmail()
                );

        assertTrue(user.isEmpty(),
                "The disabled system account should not be returned " +
                        "by the enabled-user email query.");
    }
}