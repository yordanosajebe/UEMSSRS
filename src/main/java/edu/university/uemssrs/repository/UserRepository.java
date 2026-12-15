package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.User;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    // Find a user by username
    Optional<User> findByUsername(String username);

    // Find a user by email
    Optional<User> findByEmail(String email);

    // Check whether a username already exists
    boolean existsByUsername(String username);

    // Check whether a username already exists (case-insensitive)
    boolean existsByUsernameIgnoreCase(String username);

    // Check whether an email already exists
    boolean existsByEmail(String email);

    // Check whether an email already exists (case-insensitive)
    boolean existsByEmailIgnoreCase(String email);

    // Find an enabled user by username
    Optional<User> findByUsernameAndEnabledTrue(String username);

    // Find an enabled user by email
    Optional<User> findByEmailAndEnabledTrue(String email);

}