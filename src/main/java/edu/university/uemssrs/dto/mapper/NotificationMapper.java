package edu.university.uemssrs.dto.mapper;

import edu.university.uemssrs.dto.response.NotificationResponse;
import edu.university.uemssrs.entity.Notification;
import org.springframework.stereotype.Component;

@Component
public class NotificationMapper {

    public NotificationResponse toResponse(Notification notification) {

        if (notification == null) {
            return null;
        }

        NotificationResponse response = new NotificationResponse();

        response.setId(notification.getId());
        response.setTitle(notification.getTitle());
        response.setMessage(notification.getMessage());
        response.setType(notification.getType());
        response.setRead(notification.isRead());
        response.setCreatedAt(notification.getCreatedAt());
        response.setReadAt(notification.getReadAt());
        response.setArchived(notification.isArchived());
        response.setArchivedAt(notification.getArchivedAt());

        return response;
    }
}