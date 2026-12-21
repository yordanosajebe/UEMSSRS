package edu.university.uemssrs.dto.mapper;

import edu.university.uemssrs.dto.response.CommunicationResponse;
import edu.university.uemssrs.entity.Communication;
import org.springframework.stereotype.Component;

@Component
public class CommunicationMapper {

    public CommunicationResponse toResponse(
            Communication communication) {

        if (communication == null) {
            return null;
        }

        CommunicationResponse response = new CommunicationResponse();

        response.setId(communication.getId());

        if (communication.getSafeguardingCase() != null) {
            response.setCaseId(
                    communication.getSafeguardingCase().getId()
            );
        }

        if (communication.getSender() != null) {
            response.setSenderId(
                    communication.getSender().getId()
            );

            response.setSenderUsername(
                    communication.getSender().getUsername()
            );
        }

        if (communication.getRecipient() != null) {
            response.setRecipientId(
                    communication.getRecipient().getId()
            );

            response.setRecipientUsername(
                    communication.getRecipient().getUsername()
            );
        }

        response.setMessage(communication.getMessage());
        response.setConfidential(communication.isConfidential());
        response.setStatus(communication.getStatus());
        response.setSentAt(communication.getSentAt());
        response.setReadAt(communication.getReadAt());

        return response;
    }
}