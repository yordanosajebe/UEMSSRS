package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.ReportFollowUpMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ReportFollowUpMessageRepository extends JpaRepository<ReportFollowUpMessage, UUID> {

    List<ReportFollowUpMessage> findByReport_IdOrderByCreatedAtAsc(UUID reportId);
}
