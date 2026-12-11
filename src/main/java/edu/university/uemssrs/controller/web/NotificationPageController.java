package edu.university.uemssrs.controller.web;

import edu.university.uemssrs.dto.response.NotificationResponse;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.exception.ResourceNotFoundException;
import edu.university.uemssrs.security.CurrentUserService;
import edu.university.uemssrs.service.NotificationService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.UUID;

/**
 * Displays and manages notifications belonging to the authenticated user.
 */
@Controller
@RequestMapping("/notifications")
public class NotificationPageController {

    private static final int PAGE_SIZE = 10;

    private final NotificationService notificationService;
    private final CurrentUserService currentUserService;

    public NotificationPageController(
            NotificationService notificationService,
            CurrentUserService currentUserService) {

        this.notificationService = notificationService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public String notifications(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            Model model) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        int safePage = Math.max(page, 0);

        Pageable pageable = PageRequest.of(
                safePage,
                PAGE_SIZE,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Page<NotificationResponse> notifications =
                notificationService.getActiveNotificationResponses(
                        currentUser.getId(),
                        pageable
                );

        model.addAttribute("activeNav", "notifications");
        model.addAttribute("pageTitle", "Notifications");
        model.addAttribute("pageSubtitle", "ACCOUNT ALERTS");
        model.addAttribute("notifications", notifications);
        model.addAttribute("totalNotifications", notifications.getTotalElements());
        model.addAttribute("currentPage", notifications.getNumber());
        model.addAttribute("totalPages", notifications.getTotalPages());
        model.addAttribute("hasPrevious", notifications.hasPrevious());
        model.addAttribute("hasNext", notifications.hasNext());

        return "portal/notifications";
    }

    @PostMapping("/{notificationId}/read")
    public String markAsRead(
            @PathVariable UUID notificationId,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        User currentUser = currentUserService.getRequiredUser(authentication);

        try {
            notificationService.markAsRead(notificationId, currentUser.getId());
            redirectAttributes.addFlashAttribute("successMessage", "Notification marked as read.");
        } catch (ResourceNotFoundException | IllegalArgumentException | IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", "The notification could not be marked as read.");
        }

        return "redirect:/notifications";
    }

    @PostMapping("/{notificationId}/archive")
    public String archiveNotification(
            @PathVariable UUID notificationId,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        User currentUser = currentUserService.getRequiredUser(authentication);

        try {
            notificationService.archiveNotification(notificationId, currentUser.getId());
            redirectAttributes.addFlashAttribute("successMessage", "Notification archived successfully.");
        } catch (ResourceNotFoundException | IllegalArgumentException | IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", "The notification could not be archived.");
        }

        return "redirect:/notifications";
    }
}
