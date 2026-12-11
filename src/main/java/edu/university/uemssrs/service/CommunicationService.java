package edu.university.uemssrs.service;

import edu.university.uemssrs.entity.Communication;
import edu.university.uemssrs.entity.CommunicationStatus;
import edu.university.uemssrs.entity.SafeguardingCase;
import edu.university.uemssrs.entity.User;

import edu.university.uemssrs.repository.CommunicationRepository;
import edu.university.uemssrs.repository.SafeguardingCaseRepository;
import edu.university.uemssrs.repository.UserRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class CommunicationService {

    private final CommunicationRepository communicationRepository;
    private final SafeguardingCaseRepository caseRepository;
    private final UserRepository userRepository;

    public CommunicationService(
            CommunicationRepository communicationRepository,
            SafeguardingCaseRepository caseRepository,
            UserRepository userRepository
    ) {
        this.communicationRepository = communicationRepository;
        this.caseRepository = caseRepository;
        this.userRepository = userRepository;
    }

    // Send a communication associated with a safeguarding case.
    public Communication sendCommunication(
            UUID caseId,
            UUID senderId,
            UUID recipientId,
            String message,
            boolean confidential
    ) {

        validateMessage(caseId, senderId, recipientId, message);

        SafeguardingCase safeguardingCase = caseRepository
                .findById(caseId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Safeguarding case not found."
                        )
                );

        User sender = userRepository
                .findById(senderId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Message sender not found."
                        )
                );

        User recipient = null;

        if (recipientId != null) {
            recipient = userRepository.findById(recipientId)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Message recipient not found."
                            )
                    );

            if (senderId.equals(recipientId)) {
                throw new IllegalArgumentException(
                        "A user cannot send a message to themselves."
                );
            }
        }

        Communication communication = new Communication();

        communication.setSafeguardingCase(safeguardingCase);
        communication.setSender(sender);
        communication.setRecipient(recipient);
        communication.setMessage(message.trim());
        communication.setConfidential(confidential);

        return communicationRepository.save(communication);
    }

    // Find a communication by ID.
    @Transactional(readOnly = true)
    public Communication findById(UUID communicationId) {

        validateId(communicationId, "Communication ID");

        return communicationRepository.findById(communicationId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Communication not found."
                        )
                );
    }

    // Retrieve communications belonging to a case.
    @Transactional(readOnly = true)
    public Page<Communication> getCommunicationsByCase(
            UUID caseId,
            Pageable pageable
    ) {

        validateExistingCase(caseId);
        validatePageable(pageable);

        return communicationRepository
                .findBySafeguardingCase_IdOrderBySentAtDesc(
                        caseId,
                        pageable
                );
    }

    // Retrieve messages sent by a user.
    @Transactional(readOnly = true)
    public Page<Communication> getCommunicationsBySender(
            UUID senderId,
            Pageable pageable
    ) {

        validateExistingUser(senderId);
        validatePageable(pageable);

        return communicationRepository
                .findBySender_IdOrderBySentAtDesc(
                        senderId,
                        pageable
                );
    }

    // Retrieve messages received by a user.
    @Transactional(readOnly = true)
    public Page<Communication> getCommunicationsByRecipient(
            UUID recipientId,
            Pageable pageable
    ) {

        validateExistingUser(recipientId);
        validatePageable(pageable);

        return communicationRepository
                .findByRecipient_IdOrderBySentAtDesc(
                        recipientId,
                        pageable
                );
    }

    // Retrieve communications for a case filtered by status.
    @Transactional(readOnly = true)
    public List<Communication> getCaseCommunicationsByStatus(
            UUID caseId,
            CommunicationStatus status
    ) {

        validateExistingCase(caseId);
        validateStatus(status);

        return communicationRepository
                .findBySafeguardingCase_IdAndStatusOrderBySentAtDesc(
                        caseId,
                        status
                );
    }

    // Retrieve messages sent by a user with a particular status.
    @Transactional(readOnly = true)
    public Page<Communication> getSentCommunicationsByStatus(
            UUID senderId,
            CommunicationStatus status,
            Pageable pageable
    ) {

        validateExistingUser(senderId);
        validateStatus(status);
        validatePageable(pageable);

        return communicationRepository
                .findBySender_IdAndStatusOrderBySentAtDesc(
                        senderId,
                        status,
                        pageable
                );
    }

    // Retrieve messages received by a user with a particular status.
    @Transactional(readOnly = true)
    public Page<Communication> getReceivedCommunicationsByStatus(
            UUID recipientId,
            CommunicationStatus status,
            Pageable pageable
    ) {

        validateExistingUser(recipientId);
        validateStatus(status);
        validatePageable(pageable);

        return communicationRepository
                .findByRecipient_IdAndStatusOrderBySentAtDesc(
                        recipientId,
                        status,
                        pageable
                );
    }

    // Mark a communication as read.
    public Communication markCommunicationAsRead(UUID communicationId) {

        Communication communication = findById(communicationId);

        communication.markAsRead();

        return communicationRepository.save(communication);
    }

    // Archive a communication.
    public Communication archiveCommunication(UUID communicationId) {

        Communication communication = findById(communicationId);

        communication.archive();

        return communicationRepository.save(communication);
    }

    // Count communications belonging to a case.
    @Transactional(readOnly = true)
    public long countCommunicationsByCase(UUID caseId) {

        validateExistingCase(caseId);

        return communicationRepository
                .countBySafeguardingCase_Id(caseId);
    }

    // Count messages sent by a user.
    @Transactional(readOnly = true)
    public long countCommunicationsBySender(UUID senderId) {

        validateExistingUser(senderId);

        return communicationRepository.countBySender_Id(senderId);
    }

    // Count messages received by a user.
    @Transactional(readOnly = true)
    public long countCommunicationsByRecipient(UUID recipientId) {

        validateExistingUser(recipientId);

        return communicationRepository.countByRecipient_Id(recipientId);
    }

    // Retrieve all communications with pagination.
    @Transactional(readOnly = true)
    public Page<Communication> getAllCommunications(Pageable pageable) {

        validatePageable(pageable);

        return communicationRepository
                .findAllByOrderBySentAtDesc(pageable);
    }

    // Check whether a communication exists.
    @Transactional(readOnly = true)
    public boolean communicationExists(UUID communicationId) {

        if (communicationId == null) {
            return false;
        }

        return communicationRepository.existsById(communicationId);
    }

    // Validate message information.
    private void validateMessage(
            UUID caseId,
            UUID senderId,
            UUID recipientId,
            String message
    ) {

        validateId(caseId, "Case ID");
        validateId(senderId, "Sender ID");

        if (recipientId != null && recipientId.equals(senderId)) {
            throw new IllegalArgumentException(
                    "Sender and recipient must be different users."
            );
        }

        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException(
                    "Message content cannot be empty."
            );
        }

        if (message.trim().length() > 5000) {
            throw new IllegalArgumentException(
                    "Message cannot exceed 5000 characters."
            );
        }
    }

    private void validateExistingCase(UUID caseId) {

        validateId(caseId, "Case ID");

        if (!caseRepository.existsById(caseId)) {
            throw new IllegalArgumentException(
                    "Safeguarding case not found."
            );
        }
    }

    private void validateExistingUser(UUID userId) {

        validateId(userId, "User ID");

        if (!userRepository.existsById(userId)) {
            throw new IllegalArgumentException(
                    "User not found."
            );
        }
    }

    private void validateStatus(CommunicationStatus status) {

        if (status == null) {
            throw new IllegalArgumentException(
                    "Communication status cannot be null."
            );
        }
    }

    private void validateId(UUID id, String fieldName) {

        if (id == null) {
            throw new IllegalArgumentException(
                    fieldName + " cannot be null."
            );
        }
    }

    private void validatePageable(Pageable pageable) {

        if (pageable == null) {
            throw new IllegalArgumentException(
                    "Pagination information cannot be null."
            );
        }
    }
}