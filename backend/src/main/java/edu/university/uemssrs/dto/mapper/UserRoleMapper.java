package edu.university.uemssrs.dto.mapper;

import edu.university.uemssrs.dto.response.UserRoleResponse;
import edu.university.uemssrs.entity.UserRole;
import org.springframework.stereotype.Component;

@Component
public class UserRoleMapper {

    public UserRoleResponse toResponse(UserRole userRole) {

        if (userRole == null) {
            return null;
        }

        UserRoleResponse response = new UserRoleResponse();

        response.setId(userRole.getId());

        // User information
        if (userRole.getUser() != null) {
            response.setUserId(userRole.getUser().getId());
            response.setUsername(userRole.getUser().getUsername());
        }

        // Role information
        if (userRole.getRole() != null
                && userRole.getRole().getName() != null) {

            response.setRoleName(
                    userRole.getRole().getName().name()
            );
        }

        // Assignment information
        if (userRole.getAssignedBy() != null) {
            response.setAssignedById(
                    userRole.getAssignedBy().getId()
            );
        }

        response.setAssignedAt(userRole.getAssignedAt());
        response.setActive(userRole.isActive());
        response.setAssignmentReason(userRole.getAssignmentReason());

        // Revocation information
        if (userRole.getRevokedBy() != null) {
            response.setRevokedById(
                    userRole.getRevokedBy().getId()
            );
        }

        response.setRevokedAt(userRole.getRevokedAt());
        response.setRevocationReason(userRole.getRevocationReason());

        return response;
    }
}