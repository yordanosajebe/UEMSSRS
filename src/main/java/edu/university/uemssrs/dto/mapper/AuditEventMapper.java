package edu.university.uemssrs.dto.mapper;

import edu.university.uemssrs.dto.response.AuditEventResponse;
import edu.university.uemssrs.entity.AuditEvent;
import org.springframework.stereotype.Component;

@Component
public class AuditEventMapper {

    public AuditEventResponse toResponse(AuditEvent event) {

        if (event == null) {
            return null;
        }

        AuditEventResponse response = new AuditEventResponse();

        response.setId(event.getId());

        if (event.getUser() != null) {
            response.setUserId(event.getUser().getId());
            response.setUsername(event.getUser().getUsername());
        }

        response.setAction(event.getAction());
        response.setEntityType(event.getEntityType());
        response.setEntityId(event.getEntityId());
        response.setDetails(event.getDetails());
        response.setIpAddress(event.getIpAddress());

        // Convert OffsetDateTime to LocalDateTime
        response.setOccurredAt(
                event.getOccurredAt() == null
                        ? null
                        : event.getOccurredAt().toLocalDateTime()
        );

        return response;
    }
}