package edu.university.uemssrs.service;

import edu.university.uemssrs.entity.Evidence;
import edu.university.uemssrs.entity.EvidenceStatus;
import edu.university.uemssrs.entity.Report;
import edu.university.uemssrs.entity.SafeguardingCase;
import edu.university.uemssrs.entity.User;

import edu.university.uemssrs.exception.ResourceNotFoundException;
import edu.university.uemssrs.repository.EvidenceRepository;
import edu.university.uemssrs.repository.ReportRepository;
import edu.university.uemssrs.repository.SafeguardingCaseRepository;
import edu.university.uemssrs.repository.UserRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class EvidenceService {

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    private final EvidenceRepository evidenceRepository;
    private final SafeguardingCaseRepository caseRepository;
    private final UserRepository userRepository;
    private final ReportRepository reportRepository;
    private final EvidenceStorageService evidenceStorageService;

    public EvidenceService(
            EvidenceRepository evidenceRepository,
            SafeguardingCaseRepository caseRepository,
            UserRepository userRepository
    ) {
        this(evidenceRepository, caseRepository, userRepository, null, null);
    }

    @Autowired
    public EvidenceService(
            EvidenceRepository evidenceRepository,
            SafeguardingCaseRepository caseRepository,
            UserRepository userRepository,
            ReportRepository reportRepository,
            EvidenceStorageService evidenceStorageService
    ) {
        this.evidenceRepository = evidenceRepository;
        this.caseRepository = caseRepository;
        this.userRepository = userRepository;
        this.reportRepository = reportRepository;
        this.evidenceStorageService = evidenceStorageService;
    }

    // Register evidence metadata for an existing privately stored file.
    public Evidence registerEvidence(
            UUID caseId,
            UUID uploadedById,
            String originalFileName,
            String contentType,
            Long fileSize,
            String storageKey,
            String fileChecksum,
            String description
    ) {

        validateEvidence(
                caseId,
                uploadedById,
                originalFileName,
                contentType,
                fileSize,
                storageKey,
                description
        );

        SafeguardingCase safeguardingCase = caseRepository
                .findById(caseId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Safeguarding case not found."
                        )
                );

        User uploadedBy = userRepository
                .findById(uploadedById)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Uploading user not found."
                        )
                );

        String normalizedStorageKey = storageKey.trim();

        if (evidenceRepository.existsByStorageKey(normalizedStorageKey)) {
            throw new IllegalArgumentException(
                    "This storage key is already registered."
            );
        }

        Evidence evidence = new Evidence();

        evidence.setSafeguardingCase(safeguardingCase);
        evidence.setUploadedBy(uploadedBy);
        evidence.setOriginalFileName(originalFileName.trim());
        evidence.setContentType(contentType.trim().toLowerCase());
        evidence.setFileSize(fileSize);
        evidence.setStorageKey(normalizedStorageKey);
        evidence.setFileChecksum(
                fileChecksum == null || fileChecksum.isBlank()
                        ? null
                        : fileChecksum.trim()
        );
        evidence.setDescription(
                description == null || description.isBlank()
                        ? null
                        : description.trim()
        );

        return evidenceRepository.save(evidence);
    }

    /**
     * Securely stores an uploaded file and attaches it to a safeguarding case.
     */
    public Evidence attachCaseEvidence(
            UUID caseId,
            UUID uploadedById,
            MultipartFile file,
            String description
    ) {
        validateId(caseId, "Case ID");
        validateId(uploadedById, "Uploader ID");
        validateDescriptionLength(description);

        if (evidenceStorageService == null) {
            throw new IllegalStateException("Evidence storage service is not configured.");
        }

        SafeguardingCase safeguardingCase = caseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("Safeguarding case not found: " + caseId));

        User uploadedBy = userRepository.findById(uploadedById)
                .orElseThrow(() -> new ResourceNotFoundException("Uploading user not found: " + uploadedById));

        EvidenceStorageService.StoredEvidenceFile stored = evidenceStorageService.store(file);

        Evidence evidence = new Evidence();
        evidence.setSafeguardingCase(safeguardingCase);
        evidence.setUploadedBy(uploadedBy);
        evidence.setOriginalFileName(stored.originalFileName());
        evidence.setContentType(stored.contentType());
        evidence.setFileSize(stored.fileSize());
        evidence.setStorageKey(stored.storageKey());
        evidence.setFileChecksum(stored.fileChecksum());
        evidence.setDescription(normalizeDescription(description));

        return evidenceRepository.save(evidence);
    }

    /**
     * Securely stores an uploaded file and attaches it to a report (anonymous or identified).
     * For anonymous reports, uploadedBy is kept null to preserve reporter privacy.
     */
    public Evidence attachReportEvidence(
            UUID reportId,
            UUID uploadedById,
            MultipartFile file,
            String description
    ) {
        validateId(reportId, "Report ID");
        validateDescriptionLength(description);

        if (reportRepository == null || evidenceStorageService == null) {
            throw new IllegalStateException("Report evidence storage is not configured.");
        }

        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Report not found: " + reportId));

        User uploadedBy = null;
        if (!report.isAnonymous() && uploadedById != null) {
            uploadedBy = userRepository.findById(uploadedById)
                    .orElseThrow(() -> new ResourceNotFoundException("Uploading user not found: " + uploadedById));
        }

        EvidenceStorageService.StoredEvidenceFile stored = evidenceStorageService.store(file);

        Evidence evidence = new Evidence();
        evidence.setReport(report);
        evidence.setUploadedBy(uploadedBy);
        evidence.setOriginalFileName(stored.originalFileName());
        evidence.setContentType(stored.contentType());
        evidence.setFileSize(stored.fileSize());
        evidence.setStorageKey(stored.storageKey());
        evidence.setFileChecksum(stored.fileChecksum());
        evidence.setDescription(normalizeDescription(description));

        return evidenceRepository.save(evidence);
    }

    /**
     * Retrieves all evidence attached to a report.
     */
    @Transactional(readOnly = true)
    public List<Evidence> getEvidenceByReport(UUID reportId) {
        validateId(reportId, "Report ID");
        if (reportRepository != null && !reportRepository.existsById(reportId)) {
            throw new ResourceNotFoundException("Report not found: " + reportId);
        }
        return evidenceRepository.findByReport_IdOrderByUploadedAtDesc(reportId);
    }

    /**
     * Loads the stored evidence resource after verifying its SHA-256 checksum.
     */
    @Transactional(readOnly = true)
    public Resource loadEvidenceResource(Evidence evidence) {
        if (evidence == null) {
            throw new ResourceNotFoundException("Evidence record not found.");
        }
        if (evidenceStorageService == null) {
            throw new IllegalStateException("Evidence storage service is not configured.");
        }
        return evidenceStorageService.loadAsResource(
                evidence.getStorageKey(),
                evidence.getFileChecksum()
        );
    }

    private void validateDescriptionLength(String description) {
        if (description != null && description.length() > 1000) {
            throw new IllegalArgumentException("Description cannot exceed 1000 characters.");
        }
    }

    private String normalizeDescription(String description) {
        return (description == null || description.isBlank()) ? null : description.trim();
    }

    // Find evidence by ID.
    @Transactional(readOnly = true)
    public Evidence findById(UUID evidenceId) {

        validateId(evidenceId, "Evidence ID");

        return evidenceRepository.findById(evidenceId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Evidence record not found."
                        )
                );
    }

    // Find evidence by its storage key.
    @Transactional(readOnly = true)
    public Evidence findByStorageKey(String storageKey) {

        if (storageKey == null || storageKey.isBlank()) {
            throw new IllegalArgumentException(
                    "Storage key cannot be empty."
            );
        }

        return evidenceRepository.findByStorageKey(storageKey.trim())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Evidence record not found."
                        )
                );
    }

    // Get all evidence belonging to a case.
    @Transactional(readOnly = true)
    public List<Evidence> getEvidenceByCase(UUID caseId) {

        validateExistingCase(caseId);

        return evidenceRepository
                .findBySafeguardingCase_IdOrderByUploadedAtDesc(caseId);
    }

    // Get paginated evidence belonging to a case.
    @Transactional(readOnly = true)
    public Page<Evidence> getEvidenceByCase(
            UUID caseId,
            Pageable pageable
    ) {

        validateExistingCase(caseId);
        validatePageable(pageable);

        return evidenceRepository
                .findBySafeguardingCase_IdOrderByUploadedAtDesc(
                        caseId,
                        pageable
                );
    }

    // Get evidence uploaded by a specific user.
    @Transactional(readOnly = true)
    public Page<Evidence> getEvidenceByUploader(
            UUID userId,
            Pageable pageable
    ) {

        validateExistingUser(userId);
        validatePageable(pageable);

        return evidenceRepository
                .findByUploadedBy_IdOrderByUploadedAtDesc(
                        userId,
                        pageable
                );
    }

    // Get evidence by status.
    @Transactional(readOnly = true)
    public List<Evidence> getEvidenceByStatus(EvidenceStatus status) {

        if (status == null) {
            throw new IllegalArgumentException(
                    "Evidence status cannot be null."
            );
        }

        return evidenceRepository.findByStatus(status);
    }

    // Get evidence for a case filtered by status.
    @Transactional(readOnly = true)
    public List<Evidence> getCaseEvidenceByStatus(
            UUID caseId,
            EvidenceStatus status
    ) {

        validateExistingCase(caseId);

        if (status == null) {
            throw new IllegalArgumentException(
                    "Evidence status cannot be null."
            );
        }

        return evidenceRepository
                .findBySafeguardingCase_IdAndStatusOrderByUploadedAtDesc(
                        caseId,
                        status
                );
    }

    // Archive an evidence record without deleting its history.
    public Evidence archiveEvidence(UUID evidenceId) {

        Evidence evidence = findById(evidenceId);

        evidence.archive();

        return evidenceRepository.save(evidence);
    }

    // Check whether an evidence record exists.
    @Transactional(readOnly = true)
    public boolean evidenceExists(UUID evidenceId) {

        if (evidenceId == null) {
            return false;
        }

        return evidenceRepository.existsById(evidenceId);
    }

    // Check whether a storage key is registered.
    @Transactional(readOnly = true)
    public boolean storageKeyExists(String storageKey) {

        if (storageKey == null || storageKey.isBlank()) {
            return false;
        }

        return evidenceRepository.existsByStorageKey(storageKey.trim());
    }

    // Count evidence belonging to a case.
    @Transactional(readOnly = true)
    public long countEvidenceByCase(UUID caseId) {

        validateExistingCase(caseId);

        return evidenceRepository.countBySafeguardingCase_Id(caseId);
    }

    // Count evidence uploaded by a user.
    @Transactional(readOnly = true)
    public long countEvidenceByUploader(UUID userId) {

        validateExistingUser(userId);

        return evidenceRepository.countByUploadedBy_Id(userId);
    }

    // Retrieve all evidence with pagination.
    @Transactional(readOnly = true)
    public Page<Evidence> getAllEvidence(Pageable pageable) {

        validatePageable(pageable);

        return evidenceRepository
                .findAllByOrderByUploadedAtDesc(pageable);
    }

    // Validate evidence registration information.
    private void validateEvidence(
            UUID caseId,
            UUID uploadedById,
            String originalFileName,
            String contentType,
            Long fileSize,
            String storageKey,
            String description
    ) {

        validateId(caseId, "Case ID");
        validateId(uploadedById, "Uploader ID");

        if (originalFileName == null || originalFileName.isBlank()) {
            throw new IllegalArgumentException(
                    "Original file name is required."
            );
        }

        if (originalFileName.trim().length() > 255) {
            throw new IllegalArgumentException(
                    "File name cannot exceed 255 characters."
            );
        }

        if (contentType == null || contentType.isBlank()) {
            throw new IllegalArgumentException(
                    "Content type is required."
            );
        }

        if (contentType.trim().length() > 150) {
            throw new IllegalArgumentException(
                    "Content type cannot exceed 150 characters."
            );
        }

        if (fileSize == null || fileSize <= 0) {
            throw new IllegalArgumentException(
                    "File size must be greater than zero."
            );
        }

        if (fileSize > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "File size cannot exceed 10 MB."
            );
        }

        if (storageKey == null || storageKey.isBlank()) {
            throw new IllegalArgumentException(
                    "Storage key is required."
            );
        }

        if (storageKey.trim().length() > 500) {
            throw new IllegalArgumentException(
                    "Storage key cannot exceed 500 characters."
            );
        }

        if (description != null && description.length() > 1000) {
            throw new IllegalArgumentException(
                    "Description cannot exceed 1000 characters."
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