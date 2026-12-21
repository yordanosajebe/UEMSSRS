package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.Notification;
import edu.university.uemssrs.entity.NotificationType;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.repository.NotificationRepository;
import edu.university.uemssrs.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class NotificationRepositoryTests {

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private UserRepository userRepository;

    private User recipient;
    private User anotherUser;

    private Notification unreadNotification;
    private Notification readNotification;
    private Notification archivedNotification;

    @BeforeEach
    void setUp() {

        String uniqueId = UUID.randomUUID().toString();

        // Create the primary recipient.
        recipient = userRepository.save(
                new User(
                        "recipient_" + uniqueId,
                        "Test",
                        "Recipient",
                        "recipient_" + uniqueId + "@example.com",
                        "test-password-hash"
                )
        );

        // Create another user for recipient-isolation tests.
        anotherUser = userRepository.save(
                new User(
                        "another_" + uniqueId,
                        "Another",
                        "User",
                        "another_" + uniqueId + "@example.com",
                        "test-password-hash"
                )
        );

        // Create an unread notification.
        unreadNotification = createNotification(
                recipient,
                NotificationType.REPORT_RECEIVED
        );

        // Create a read notification.
        readNotification = createNotification(
                recipient,
                NotificationType.CASE_ASSIGNED
        );

        readNotification.markAsRead();

        // Create an archived notification.
        archivedNotification = createNotification(
                recipient,
                NotificationType.GENERAL
        );

        archivedNotification.archive();

        // Persist the notifications.
        unreadNotification =
                notificationRepository.save(unreadNotification);

        readNotification =
                notificationRepository.save(readNotification);

        archivedNotification =
                notificationRepository.save(archivedNotification);

        // Create a notification for another user.
        Notification anotherUsersNotification = createNotification(
                anotherUser,
                NotificationType.STATUS_UPDATED
        );

        notificationRepository.save(anotherUsersNotification);
    }

    // Helper method for creating valid notifications.

    private Notification createNotification(
            User recipient,
            NotificationType type
    ) {

        Notification notification = new Notification();

        notification.setRecipient(recipient);
        notification.setTitle("Test Notification");
        notification.setMessage("This is a test notification.");
        notification.setType(type);

        return notification;
    }

    // TEST 1: Find notifications by recipient.

    @Test
    void shouldFindNotificationsByRecipient() {

        Page<Notification> result =
                notificationRepository
                        .findByRecipient_IdOrderByCreatedAtDesc(
                                recipient.getId(),
                                PageRequest.of(0, 10)
                        );

        assertNotNull(result);
        assertEquals(3, result.getTotalElements());
    }

    // TEST 2: Find unread notifications.

    @Test
    void shouldFindUnreadNotificationsByRecipient() {

        Page<Notification> result =
                notificationRepository
                        .findByRecipient_IdAndReadFalseOrderByCreatedAtDesc(
                                recipient.getId(),
                                PageRequest.of(0, 10)
                        );

        assertNotNull(result);
        assertEquals(2, result.getTotalElements());
    }

    // TEST 3: Find archived notifications.

    @Test
    void shouldFindArchivedNotificationsByRecipient() {

        Page<Notification> result =
                notificationRepository
                        .findByRecipient_IdAndArchivedTrueOrderByCreatedAtDesc(
                                recipient.getId(),
                                PageRequest.of(0, 10)
                        );

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());

        assertEquals(
                archivedNotification.getId(),
                result.getContent().get(0).getId()
        );
    }

    // TEST 4: Find active notifications.

    @Test
    void shouldFindActiveNotificationsByRecipient() {

        Page<Notification> result =
                notificationRepository
                        .findByRecipient_IdAndArchivedFalseOrderByCreatedAtDesc(
                                recipient.getId(),
                                PageRequest.of(0, 10)
                        );

        assertNotNull(result);
        assertEquals(2, result.getTotalElements());

        assertTrue(
                result.getContent()
                        .stream()
                        .noneMatch(Notification::isArchived)
        );
    }

    // TEST 5: Find notifications by recipient and type.

    @Test
    void shouldFindNotificationsByRecipientAndType() {

        var result =
                notificationRepository
                        .findByRecipient_IdAndTypeOrderByCreatedAtDesc(
                                recipient.getId(),
                                NotificationType.REPORT_RECEIVED
                        );

        assertNotNull(result);
        assertEquals(1, result.size());

        assertEquals(
                NotificationType.REPORT_RECEIVED,
                result.get(0).getType()
        );
    }

    // TEST 6: Find notification by ID and recipient.

    @Test
    void shouldFindNotificationByIdAndRecipient() {

        var result =
                notificationRepository.findByIdAndRecipient_Id(
                        unreadNotification.getId(),
                        recipient.getId()
                );

        assertTrue(result.isPresent());

        assertEquals(
                unreadNotification.getId(),
                result.get().getId()
        );

        // Verify that another user cannot retrieve this notification.
        var wrongRecipientResult =
                notificationRepository.findByIdAndRecipient_Id(
                        unreadNotification.getId(),
                        anotherUser.getId()
                );

        assertTrue(wrongRecipientResult.isEmpty());
    }

    // TEST 7: Count unread and non-archived notifications.

    @Test
    void shouldCountUnreadAndNonArchivedNotifications() {

        long result =
                notificationRepository
                        .countByRecipient_IdAndReadFalseAndArchivedFalse(
                                recipient.getId()
                        );

        assertEquals(1, result);
    }

    // TEST 8: Count all notifications belonging to a recipient.

    @Test
    void shouldCountAllNotificationsByRecipient() {

        long result =
                notificationRepository.countByRecipient_Id(
                        recipient.getId()
                );

        assertEquals(3, result);
    }

    // TEST 9: Count notifications by recipient and type.

    @Test
    void shouldCountNotificationsByRecipientAndType() {

        long result =
                notificationRepository.countByRecipient_IdAndType(
                        recipient.getId(),
                        NotificationType.REPORT_RECEIVED
                );

        assertEquals(1, result);
    }

    // TEST 10: Find all notifications ordered by creation date.

    @Test
    void shouldFindAllNotificationsOrderByCreatedAtDescending() {

        Page<Notification> result =
                notificationRepository.findAllByOrderByCreatedAtDesc(
                        PageRequest.of(0, 10)
                );

        assertNotNull(result);
        assertEquals(4, result.getTotalElements());
    }
}