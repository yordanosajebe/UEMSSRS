package edu.university.uemssrs.controller.web;

import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.security.CurrentUserService;
import edu.university.uemssrs.service.NotificationService;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Populates shared portal navigation attributes (username, avatar initial, unread count)
 * for authenticated portal controllers.
 */
@ControllerAdvice(assignableTypes = {
        DashboardPageController.class,
        ReportPageController.class,
        NotificationPageController.class,
        ProfilePageController.class
})
public class PortalModelAdvice {

    private final CurrentUserService currentUserService;
    private final NotificationService notificationService;

    public PortalModelAdvice(
            CurrentUserService currentUserService,
            NotificationService notificationService) {

        this.currentUserService = currentUserService;
        this.notificationService = notificationService;
    }

    @ModelAttribute
    public void populatePortalHeader(Authentication authentication, Model model) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return;
        }

        User user = currentUserService.getRequiredUser(authentication);
        String username = user.getUsername();
        String initial = (username != null && !username.isBlank())
                ? username.substring(0, 1).toUpperCase()
                : "U";

        long unreadCount = notificationService.countUnreadNotifications(user.getId());

        model.addAttribute("username", username);
        model.addAttribute("userInitial", initial);
        model.addAttribute("unreadCount", unreadCount);
        model.addAttribute("userRoles", currentUserService.getRoleLabels(authentication));
    }
}
