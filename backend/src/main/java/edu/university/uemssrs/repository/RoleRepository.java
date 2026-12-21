package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.Role;
import edu.university.uemssrs.entity.RoleName;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RoleRepository extends JpaRepository<Role, UUID> {

    // Find a role using its role name
    Optional<Role> findByName(RoleName name);

    // Check whether a role already exists
    boolean existsByName(RoleName name);

    // Retrieve all roles ordered by name
    List<Role> findAllByOrderByNameAsc();

}