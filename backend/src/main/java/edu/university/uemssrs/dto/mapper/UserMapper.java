package edu.university.uemssrs.dto.mapper;

import edu.university.uemssrs.dto.response.UserResponse;
import edu.university.uemssrs.entity.User;
import org.springframework.stereotype.Component;

import java.time.ZoneOffset;

@Component
public class UserMapper {

    public UserResponse toResponse(User user) {

        if (user == null) {
            return null;
        }

        UserResponse response = new UserResponse();

        response.setId(user.getId());
        response.setUsername(user.getUsername());
        response.setFirstName(user.getFirstName());
        response.setLastName(user.getLastName());
        response.setEmail(user.getEmail());
        response.setEnabled(user.isEnabled());

        response.setCreatedAt(
                user.getCreatedAt() == null
                        ? null
                        : user.getCreatedAt().atOffset(ZoneOffset.UTC)
        );

        return response;
    }
}