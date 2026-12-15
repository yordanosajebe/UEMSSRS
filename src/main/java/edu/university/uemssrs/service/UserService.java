
        package edu.university.uemssrs.service;

import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.exception.DuplicateResourceException;
import edu.university.uemssrs.repository.UserRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class UserService {

    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_PASSWORD_LENGTH = 100;
    private static final int MAX_BCRYPT_PASSWORD_BYTES = 72;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Register a new user.
    public User registerUser(
            String username,
            String firstName,
            String lastName,
            String email,
            String rawPassword
    ) {

        validateRegistrationDetails(
                username,
                firstName,
                lastName,
                email,
                rawPassword
        );

        String normalizedUsername = username.trim();
        String normalizedFirstName = firstName.trim();
        String normalizedLastName = lastName.trim();
        String normalizedEmail = normalizeEmail(email);

        if (userRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
            throw new DuplicateResourceException(
                    "Username is already registered."
            );
        }

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException(
                    "Email address is already registered."
            );
        }

        User user = new User(
                normalizedUsername,
                normalizedFirstName,
                normalizedLastName,
                normalizedEmail,
                passwordEncoder.encode(rawPassword)
        );

        return userRepository.save(user);
    }

    // Find a user by ID.
    @Transactional(readOnly = true)
    public Optional<User> findById(UUID userId) {

        validateUserId(userId);

        return userRepository.findById(userId);
    }

    // Find a user by username.
    @Transactional(readOnly = true)
    public Optional<User> findByUsername(String username) {

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "Username cannot be empty."
            );
        }

        return userRepository.findByUsername(username.trim());
    }

    // Find a user by email.
    @Transactional(readOnly = true)
    public Optional<User> findByEmail(String email) {

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "Email address cannot be empty."
            );
        }

        return userRepository.findByEmail(normalizeEmail(email));
    }

    // Retrieve all users using pagination.
    @Transactional(readOnly = true)
    public Page<User> getAllUsers(Pageable pageable) {

        if (pageable == null) {
            throw new IllegalArgumentException(
                    "Pagination information is required."
            );
        }

        return userRepository.findAll(pageable);
    }

    // Find enabled user by username.
    @Transactional(readOnly = true)
    public Optional<User> findEnabledUserByUsername(String username) {

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "Username cannot be empty."
            );
        }

        return userRepository.findByUsernameAndEnabledTrue(
                username.trim()
        );
    }

    // Enable a user account.
    public User enableUser(UUID userId) {

        User user = getRequiredUser(userId);

        user.setEnabled(true);

        return userRepository.save(user);
    }

    // Disable a user account.
    public User disableUser(UUID userId) {

        User user = getRequiredUser(userId);

        user.setEnabled(false);

        return userRepository.save(user);
    }

    // Change a user's password.
    public void changePassword(
            UUID userId,
            String currentPassword,
            String newPassword
    ) {

        User user = getRequiredUser(userId);

        if (currentPassword == null || currentPassword.isBlank()) {
            throw new IllegalArgumentException(
                    "Current password is required."
            );
        }

        if (!passwordEncoder.matches(
                currentPassword,
                user.getPasswordHash()
        )) {
            throw new IllegalArgumentException(
                    "Current password is incorrect."
            );
        }

        validatePassword(newPassword);

        if (passwordEncoder.matches(
                newPassword,
                user.getPasswordHash()
        )) {
            throw new IllegalArgumentException(
                    "New password must differ from the current password."
            );
        }

        user.setPasswordHash(
                passwordEncoder.encode(newPassword)
        );

        userRepository.save(user);
    }

    // Check username availability.
    @Transactional(readOnly = true)
    public boolean usernameExists(String username) {

        if (username == null || username.isBlank()) {
            return false;
        }

        return userRepository.existsByUsernameIgnoreCase(username.trim());
    }

    // Check email availability.
    @Transactional(readOnly = true)
    public boolean emailExists(String email) {

        if (email == null || email.isBlank()) {
            return false;
        }

        return userRepository.existsByEmailIgnoreCase(normalizeEmail(email));
    }

    // Retrieve a user or throw an exception.
    private User getRequiredUser(UUID userId) {

        validateUserId(userId);

        return userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "User account was not found."
                        )
                );
    }

    // Validate registration information.
    private void validateRegistrationDetails(
            String username,
            String firstName,
            String lastName,
            String email,
            String password
    ) {

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "Username is required."
            );
        }

        if (username.trim().length() < 3
                || username.trim().length() > 50) {
            throw new IllegalArgumentException(
                    "Username must contain between 3 and 50 characters."
            );
        }

        if (firstName == null || firstName.isBlank()) {
            throw new IllegalArgumentException(
                    "First name is required."
            );
        }

        if (firstName.trim().length() > 100) {
            throw new IllegalArgumentException(
                    "First name cannot exceed 100 characters."
            );
        }

        if (lastName == null || lastName.isBlank()) {
            throw new IllegalArgumentException(
                    "Last name is required."
            );
        }

        if (lastName.trim().length() > 100) {
            throw new IllegalArgumentException(
                    "Last name cannot exceed 100 characters."
            );
        }

        if (email == null || email.isBlank()
                || email.trim().length() > 150
                || !email.trim().matches(
                "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
        )) {
            throw new IllegalArgumentException(
                    "Please enter a valid email address."
            );
        }

        validatePassword(password);
    }

    // Validate password requirements.
    private void validatePassword(String password) {

        if (password == null
                || password.length() < MIN_PASSWORD_LENGTH
                || password.length() > MAX_PASSWORD_LENGTH) {

            throw new IllegalArgumentException(
                    "Password must contain between 8 and 100 characters."
            );
        }

        if (password.getBytes(StandardCharsets.UTF_8).length
                > MAX_BCRYPT_PASSWORD_BYTES) {

            throw new IllegalArgumentException(
                    "Password must not exceed 72 bytes when encoded in UTF-8."
            );
        }
    }

    // Normalize email addresses.
    private String normalizeEmail(String email) {

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "Email address cannot be empty."
            );
        }

        return email.trim().toLowerCase(Locale.ROOT);
    }

    // Validate user ID.
    private void validateUserId(UUID userId) {

        if (userId == null) {
            throw new IllegalArgumentException(
                    "User ID cannot be null."
            );
        }
    }
}
