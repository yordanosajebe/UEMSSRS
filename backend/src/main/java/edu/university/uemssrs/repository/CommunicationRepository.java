package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.Communication;
import edu.university.uemssrs.entity.CommunicationStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CommunicationRepository
        extends JpaRepository<Communication, UUID> {

    // Find communications associated with a specific case.
    Page<Communication> findBySafeguardingCase_IdOrderBySentAtDesc(
            UUID caseId,
            Pageable pageable
    );

    // Find communications sent by a specific user.
    Page<Communication> findBySender_IdOrderBySentAtDesc(
            UUID senderId,
            Pageable pageable
    );

    // Find communications received by a specific user.
    Page<Communication> findByRecipient_IdOrderBySentAtDesc(
            UUID recipientId,
            Pageable pageable
    );

    // Find communications associated with a case and status.
    List<Communication> findBySafeguardingCase_IdAndStatusOrderBySentAtDesc(
            UUID caseId,
            CommunicationStatus status
    );

    // Find communications by sender and status.
    Page<Communication> findBySender_IdAndStatusOrderBySentAtDesc(
            UUID senderId,
            CommunicationStatus status,
            Pageable pageable
    );

    // Find communications by recipient and status.
    Page<Communication> findByRecipient_IdAndStatusOrderBySentAtDesc(
            UUID recipientId,
            CommunicationStatus status,
            Pageable pageable
    );

    // Count communications associated with a case.
    long countBySafeguardingCase_Id(UUID caseId);

    // Count communications sent by a user.
    long countBySender_Id(UUID senderId);

    // Count communications received by a user.
    long countByRecipient_Id(UUID recipientId);

    // Retrieve all communications, newest first.
    Page<Communication> findAllByOrderBySentAtDesc(
            Pageable pageable
    );
}