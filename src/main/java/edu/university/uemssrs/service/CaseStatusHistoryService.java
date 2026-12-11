package edu.university.uemssrs.service;

import edu.university.uemssrs.entity.CaseStatus;
import edu.university.uemssrs.entity.CaseStatusHistory;
import edu.university.uemssrs.entity.SafeguardingCase;
import edu.university.uemssrs.entity.User;

import edu.university.uemssrs.repository.CaseStatusHistoryRepository;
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
public class CaseStatusHistoryService {

    private final CaseStatusHistoryRepository historyRepository;
    private final SafeguardingCaseRepository caseRepository;
    private final UserRepository userRepository;

    public CaseStatusHistoryService(
            CaseStatusHistoryRepository historyRepository,
            SafeguardingCaseRepository caseRepository,
            UserRepository userRepository
    ) {
        this.historyRepository = historyRepository;
        this.caseRepository = caseRepository;
        this.userRepository = userRepository;
    }

    // Change a case status and record its history atomically.
    public CaseStatusHistory changeCaseStatus(
            UUID caseId,
            CaseStatus newStatus,
            UUID changedById,
            String changeReason
    ) {

        validateStatusChange(
                caseId,
                newStatus,
                changedById,
                changeReason
        );

        SafeguardingCase safeguardingCase = caseRepository
                .findById(caseId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Safeguarding case not found."
                        )
                );

        User changedBy = userRepository
                .findById(changedById)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "User who changed the status was not found."
                        )
                );

        CaseStatus previousStatus = safeguardingCase.getStatus();

        if (previousStatus == newStatus) {
            throw new IllegalArgumentException(
                    "The case already has this status."
            );
        }

        // Update the actual case status.
        safeguardingCase.setStatus(newStatus);

        caseRepository.save(safeguardingCase);

        // Create the corresponding historical record.
        CaseStatusHistory history = new CaseStatusHistory();

        history.setSafeguardingCase(safeguardingCase);
        history.setPreviousStatus(previousStatus);
        history.setNewStatus(newStatus);
        history.setChangedBy(changedBy);
        history.setChangeReason(changeReason.trim());

        return historyRepository.save(history);
    }

    // Find a history record by its ID.
    @Transactional(readOnly = true)
    public CaseStatusHistory findById(UUID historyId) {

        if (historyId == null) {
            throw new IllegalArgumentException(
                    "History ID cannot be null."
            );
        }

        return historyRepository.findById(historyId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Case status history record not found."
                        )
                );
    }

    // Get all status changes for a specific case.
    @Transactional(readOnly = true)
    public List<CaseStatusHistory> getCaseStatusHistory(UUID caseId) {

        validateCaseId(caseId);

        if (!caseRepository.existsById(caseId)) {
            throw new IllegalArgumentException(
                    "Safeguarding case not found."
            );
        }

        return historyRepository
                .findBySafeguardingCase_IdOrderByChangedAtDesc(caseId);
    }

    // Get paginated status history for a case.
    @Transactional(readOnly = true)
    public Page<CaseStatusHistory> getCaseStatusHistory(
            UUID caseId,
            Pageable pageable
    ) {

        validateCaseId(caseId);
        validatePageable(pageable);

        if (!caseRepository.existsById(caseId)) {
            throw new IllegalArgumentException(
                    "Safeguarding case not found."
            );
        }

        return historyRepository
                .findBySafeguardingCase_IdOrderByChangedAtDesc(
                        caseId,
                        pageable
                );
    }

    // Get all status changes made by a specific user.
    @Transactional(readOnly = true)
    public List<CaseStatusHistory> getHistoryByUser(UUID userId) {

        if (userId == null) {
            throw new IllegalArgumentException(
                    "User ID cannot be null."
            );
        }

        if (!userRepository.existsById(userId)) {
            throw new IllegalArgumentException(
                    "User not found."
            );
        }

        return historyRepository
                .findByChangedBy_IdOrderByChangedAtDesc(userId);
    }

    // Count status changes for a specific case.
    @Transactional(readOnly = true)
    public long countStatusChanges(UUID caseId) {

        validateCaseId(caseId);

        if (!caseRepository.existsById(caseId)) {
            throw new IllegalArgumentException(
                    "Safeguarding case not found."
            );
        }

        return historyRepository.countBySafeguardingCase_Id(caseId);
    }

    // Get all status history with pagination.
    @Transactional(readOnly = true)
    public Page<CaseStatusHistory> getAllStatusHistory(
            Pageable pageable
    ) {

        validatePageable(pageable);

        return historyRepository
                .findAllByOrderByChangedAtDesc(pageable);
    }

    // Check whether a history record exists.
    @Transactional(readOnly = true)
    public boolean historyRecordExists(UUID historyId) {

        if (historyId == null) {
            return false;
        }

        return historyRepository.existsById(historyId);
    }

    // Validate status-change information.
    private void validateStatusChange(
            UUID caseId,
            CaseStatus newStatus,
            UUID changedById,
            String changeReason
    ) {

        validateCaseId(caseId);

        if (newStatus == null) {
            throw new IllegalArgumentException(
                    "New case status cannot be null."
            );
        }

        if (changedById == null) {
            throw new IllegalArgumentException(
                    "User making the status change cannot be null."
            );
        }

        if (changeReason == null || changeReason.isBlank()) {
            throw new IllegalArgumentException(
                    "A reason for the status change is required."
            );
        }

        if (changeReason.trim().length() > 1000) {
            throw new IllegalArgumentException(
                    "Change reason cannot exceed 1000 characters."
            );
        }
    }

    // Validate case ID.
    private void validateCaseId(UUID caseId) {

        if (caseId == null) {
            throw new IllegalArgumentException(
                    "Case ID cannot be null."
            );
        }
    }

    // Validate pagination information.
    private void validatePageable(Pageable pageable) {

        if (pageable == null) {
            throw new IllegalArgumentException(
                    "Pagination information cannot be null."
            );
        }
    }
}