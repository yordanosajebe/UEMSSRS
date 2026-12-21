package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.EmailNotificationLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface EmailNotificationLogRepository extends JpaRepository<EmailNotificationLog, UUID> {

    List<EmailNotificationLog> findByCaseReferenceIgnoreCaseOrderBySentAtDesc(String caseReference);

    List<EmailNotificationLog> findByRecipientEmailIgnoreCaseOrderBySentAtDesc(String recipientEmail);
}
