package edu.university.uemssrs.controller.api;

import edu.university.uemssrs.dto.mapper.UserMapper;
import edu.university.uemssrs.dto.request.ChangePasswordRequest;
import edu.university.uemssrs.dto.response.UserResponse;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.security.CurrentUserService;
import edu.university.uemssrs.service.UserService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * REST endpoints for the currently authenticated user's profile and password.
 */
@RestController
@RequestMapping("/api/users")
public class UserApiController {

    private final CurrentUserService currentUserService;
    private final UserService userService;
    private final UserMapper userMapper;

    public UserApiController(
            CurrentUserService currentUserService,
            UserService userService,
            UserMapper userMapper) {

        this.currentUserService = currentUserService;
        this.userService = userService;
        this.userMapper = userMapper;
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUser(Authentication authentication) {
        User currentUser = currentUserService.getRequiredUser(authentication);
        return ResponseEntity.ok(userMapper.toResponse(currentUser));
    }

    @PostMapping("/me/password")
    public ResponseEntity<Map<String, String>> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            Authentication authentication) {

        if (!request.getNewPassword().equals(request.getConfirmNewPassword())) {
            throw new IllegalArgumentException(
                    "New password and confirmation password do not match."
            );
        }

        User currentUser = currentUserService.getRequiredUser(authentication);
        userService.changePassword(
                currentUser.getId(),
                request.getCurrentPassword(),
                request.getNewPassword()
        );

        return ResponseEntity.ok(Map.of("message", "Password updated successfully."));
    }
}
