package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.UserRole;
import edu.university.uemssrs.entity.RoleName;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRoleRepository extends JpaRepository<UserRole, UUID> {

    // Retrieve all role assignments belonging to a user
    List<UserRole> findByUser_Id(UUID userId);

    // Retrieve active role assignments belonging to a user
    List<UserRole> findByUser_IdAndActiveTrue(UUID userId);

    // Retrieve assignment history for a user
    List<UserRole> findByUser_IdOrderByAssignedAtDesc(UUID userId);

    // Retrieve all users assigned to a particular role
    List<UserRole> findByRole_NameAndActiveTrue(RoleName roleName);

    // Check whether a user has a specific active role
    boolean existsByUser_IdAndRole_NameAndActiveTrue(
            UUID userId,
            RoleName roleName
    );

    // Find an active assignment for a particular user and role
    Optional<UserRole> findByUser_IdAndRole_NameAndActiveTrue(
            UUID userId,
            RoleName roleName
    );

    // Retrieve all active assignments made by a particular administrator
    List<UserRole> findByAssignedBy_IdAndActiveTrue(UUID assignedById);

    // Retrieve role assignment history, including revoked assignments
    @Query("""
        SELECT ur
        FROM UserRole ur
        WHERE ur.user.id = :userId
        ORDER BY ur.assignedAt DESC
        """)
    List<UserRole> findUserRoleHistory(@Param("userId") UUID userId);

}