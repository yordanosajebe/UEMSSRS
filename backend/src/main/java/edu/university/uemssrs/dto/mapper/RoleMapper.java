package edu.university.uemssrs.dto.mapper;

import edu.university.uemssrs.dto.response.RoleResponse;
import edu.university.uemssrs.entity.Role;
import org.springframework.stereotype.Component;

@Component
public class RoleMapper {

    public RoleResponse toResponse(Role role) {

        if (role == null) {
            return null;
        }

        RoleResponse response = new RoleResponse();

        response.setId(role.getId());

        response.setName(
                role.getName() == null
                        ? null
                        : role.getName().name()
        );

        response.setDescription(role.getDescription());

        return response;
    }
}