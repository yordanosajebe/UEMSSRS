package edu.university.uemssrs.security;

import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.entity.UserRole;
import edu.university.uemssrs.repository.UserRepository;
import edu.university.uemssrs.repository.UserRoleRepository;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;

    public CustomUserDetailsService(
            UserRepository userRepository,
            UserRoleRepository userRoleRepository) {

        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
    }

    /**
     * Loads an enabled user using either username or email.
     *
     * The read-only transaction keeps the Hibernate persistence
     * context open while associated roles are loaded.
     */
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String usernameOrEmail)
            throws UsernameNotFoundException {

        if (usernameOrEmail == null || usernameOrEmail.isBlank()) {
            throw new UsernameNotFoundException(
                    "Username or email must be provided."
            );
        }

        String identifier = usernameOrEmail.trim();

        User user = userRepository
                .findByUsernameAndEnabledTrue(identifier)
                .or(() -> userRepository.findByEmailAndEnabledTrue(
                        identifier.toLowerCase(Locale.ROOT)
                ))
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "User not found or account disabled."
                        )
                );

        // Load active role assignments within the transaction.
        List<UserRole> userRoles =
                userRoleRepository.findByUser_IdAndActiveTrue(user.getId());

        // Convert assigned roles into Spring Security authorities.
        List<SimpleGrantedAuthority> authorities = userRoles.stream()
                .map(UserRole::getRole)
                .filter(role -> role != null && role.getName() != null)
                .map(role -> new SimpleGrantedAuthority(
                        "ROLE_" + role.getName().name()
                ))
                .distinct()
                .toList();

        // Build Spring Security user details.
        return org.springframework.security.core.userdetails.User
                .withUsername(user.getUsername())
                .password(user.getPasswordHash())
                .authorities(authorities)
                .disabled(!user.isEnabled())
                .build();
    }
}