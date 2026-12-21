package edu.university.uemssrs.controller.web;

import edu.university.uemssrs.dto.mapper.UserMapper;
import edu.university.uemssrs.dto.request.ChangePasswordRequest;
import edu.university.uemssrs.dto.response.UserResponse;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.security.CurrentUserService;
import edu.university.uemssrs.service.UserService;

import jakarta.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Displays the authenticated user's profile and handles password updates.
 */
@Controller
@RequestMapping("/profile")
public class ProfilePageController {

    private final CurrentUserService currentUserService;
    private final UserService userService;
    private final UserMapper userMapper;

    public ProfilePageController(
            CurrentUserService currentUserService,
            UserService userService,
            UserMapper userMapper) {

        this.currentUserService = currentUserService;
        this.userService = userService;
        this.userMapper = userMapper;
    }

    @GetMapping
    public String profile(Authentication authentication, Model model) {
        User user = currentUserService.getRequiredUser(authentication);
        if (!model.containsAttribute("passwordForm")) {
            model.addAttribute("passwordForm", new ChangePasswordRequest());
        }
        populateProfileModel(user, model);
        return "portal/profile";
    }

    @PostMapping("/password")
    public String changePassword(
            Authentication authentication,
            @Valid @ModelAttribute("passwordForm") ChangePasswordRequest passwordForm,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        User user = currentUserService.getRequiredUser(authentication);

        if (!bindingResult.hasErrors()
                && !passwordForm.getNewPassword().equals(passwordForm.getConfirmNewPassword())) {
            bindingResult.rejectValue(
                    "confirmNewPassword",
                    "password.mismatch",
                    "New password and confirmation password do not match."
            );
        }

        if (bindingResult.hasErrors()) {
            populateProfileModel(user, model);
            return "portal/profile";
        }

        try {
            userService.changePassword(
                    user.getId(),
                    passwordForm.getCurrentPassword(),
                    passwordForm.getNewPassword()
            );
            redirectAttributes.addFlashAttribute("successMessage", "Your password has been updated.");
            return "redirect:/profile";
        } catch (IllegalArgumentException exception) {
            model.addAttribute("errorMessage", exception.getMessage());
            populateProfileModel(user, model);
            return "portal/profile";
        }
    }

    private void populateProfileModel(User user, Model model) {
        UserResponse profile = userMapper.toResponse(user);
        String avatarLetter = (profile.getFirstName() != null && !profile.getFirstName().isBlank())
                ? profile.getFirstName().substring(0, 1).toUpperCase()
                : "U";

        model.addAttribute("activeNav", "profile");
        model.addAttribute("pageTitle", "My Profile");
        model.addAttribute("pageSubtitle", "ACCOUNT SETTINGS");
        model.addAttribute("profile", profile);
        model.addAttribute("profileAvatarLetter", avatarLetter);
    }
}
