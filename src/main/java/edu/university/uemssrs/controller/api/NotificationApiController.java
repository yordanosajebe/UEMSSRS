package edu.university.uemssrs.controller.api;

import edu.university.uemssrs.dto.response.NotificationResponse;
import edu.university.uemssrs.dto.response.PageResponse;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.security.CurrentUserService;
import edu.university.uemssrs.service.NotificationService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

/**
 * REST endpoints for managing the authenticated user's notifications.
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationApiController {

    private static final int MAX_PAGE_SIZE = 50;

    private final NotificationService notificationService;
    private final CurrentUserService currentUserService;

    public NotificationApiController(
            NotificationService notificationService,
            CurrentUserService currentUserService) {

        this.notificationService = notificationService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public ResponseEntity<PageResponse<NotificationResponse>> getMyNotifications(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Page<NotificationResponse> notifications =
                notificationService.getActiveNotificationResponses(
                        currentUser.getId(),
                        pageable
                );

        return ResponseEntity.ok(new PageResponse<>(notifications));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> getUnreadCount(Authentication authentication) {
        User currentUser = currentUserService.getRequiredUser(authentication);
        long unreadCount = notificationService.countUnreadNotifications(currentUser.getId());
        return ResponseEntity.ok(Map.of("unreadCount", unreadCount));
    }

    @PostMapping("/{notificationId}/read")
    public ResponseEntity<NotificationResponse> markAsRead(
            @PathVariable UUID notificationId,
            Authentication authentication) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        return ResponseEntity.ok(
                notificationService.markAsReadResponse(notificationId, currentUser.getId())
        );
    }

    @PostMapping("/{notificationId}/archive")
    public ResponseEntity<NotificationResponse> archiveNotification(
            @PathVariable UUID notificationId,
            Authentication authentication) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        return ResponseEntity.ok(
                notificationService.archiveNotificationResponse(notificationId, currentUser.getId())
        );
    }
}
