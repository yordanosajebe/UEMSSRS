package edu.university.uemssrs.service;

import edu.university.uemssrs.entity.SafeguardingCase;
import edu.university.uemssrs.entity.CaseStatus;
import edu.university.uemssrs.repository.CaseAssignmentRepository;
import edu.university.uemssrs.repository.SafeguardingCaseRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class SafeguardingCaseService {

    private static final int MAX_REFERENCE_LENGTH = 50;
    private static final int MAX_TITLE_LENGTH = 200;
    private static final int MAX_SUMMARY_LENGTH = 5000;
    private static final int MIN_SEARCH_LENGTH = 2;

    private final SafeguardingCaseRepository caseRepository;
    private final CaseAssignmentRepository caseAssignmentRepository;

    public SafeguardingCaseService(
            SafeguardingCaseRepository caseRepository) {
        this(caseRepository, null);
    }

    @Autowired
    public SafeguardingCaseService(
            SafeguardingCaseRepository caseRepository,
            CaseAssignmentRepository caseAssignmentRepository) {

        this.caseRepository = caseRepository;
        this.caseAssignmentRepository = caseAssignmentRepository;
    }

    // --------------------------------------------------
    // 1. CREATE A SAFEGUARDING CASE
    // --------------------------------------------------

    @Transactional
    public SafeguardingCase createCase(
            String caseReference,
            String title,
            String summary) {

        String normalizedReference =
                normalizeCaseReference(caseReference);

        String normalizedTitle =
                normalizeTitle(title);

        String normalizedSummary =
                normalizeSummary(summary);

        if (caseRepository.existsByCaseReference(normalizedReference)) {
            throw new IllegalArgumentException(
                    "A case with this reference already exists."
            );
        }

        SafeguardingCase safeguardingCase = new SafeguardingCase();

        safeguardingCase.setCaseReference(normalizedReference);
        safeguardingCase.setTitle(normalizedTitle);
        safeguardingCase.setSummary(normalizedSummary);
        safeguardingCase.setStatus(CaseStatus.OPEN);

        return caseRepository.save(safeguardingCase);
    }

    // --------------------------------------------------
    // 2. FIND CASE BY UUID
    // --------------------------------------------------

    public SafeguardingCase findById(UUID caseId) {

        validateId(caseId);

        return caseRepository.findById(caseId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Safeguarding case not found."
                        )
                );
    }

    // --------------------------------------------------
    // 3. FIND CASE BY REFERENCE
    // --------------------------------------------------

    public SafeguardingCase findByCaseReference(
            String caseReference) {

        String normalizedReference =
                normalizeCaseReference(caseReference);

        return caseRepository.findByCaseReference(
                        normalizedReference
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "No safeguarding case found with this reference."
                        )
                );
    }

    // --------------------------------------------------
    // 4. RETRIEVE ALL CASES
    // --------------------------------------------------

    public Page<SafeguardingCase> getAllCases(
            Pageable pageable) {

        validatePageable(pageable);

        return caseRepository.findAllByOrderByCreatedAtDesc(
                pageable
        );
    }

    // --------------------------------------------------
    // 5. RETRIEVE CASES BY STATUS
    // --------------------------------------------------

    public Page<SafeguardingCase> getCasesByStatus(
            CaseStatus status,
            Pageable pageable) {

        validateStatus(status);
        validatePageable(pageable);

        return caseRepository.findByStatusOrderByCreatedAtDesc(
                status,
                pageable
        );
    }

    // --------------------------------------------------
    // 6. RETRIEVE CASES BY STATUS WITHOUT PAGINATION
    // --------------------------------------------------

    public List<SafeguardingCase> getCasesByStatus(
            CaseStatus status) {

        validateStatus(status);

        return caseRepository.findByStatus(status);
    }

    // --------------------------------------------------
    // 7. SEARCH CASES BY TITLE
    // --------------------------------------------------

    public Page<SafeguardingCase> searchCasesByTitle(
            String keyword,
            Pageable pageable) {

        String normalizedKeyword =
                normalizeSearchKeyword(keyword);

        validatePageable(pageable);

        return caseRepository.findByTitleContainingIgnoreCase(
                normalizedKeyword,
                pageable
        );
    }

    // --------------------------------------------------
    // 8. SEARCH CASES BY TITLE OR SUMMARY
    // --------------------------------------------------

    public Page<SafeguardingCase> searchCases(
            String keyword,
            Pageable pageable) {

        String normalizedKeyword =
                normalizeSearchKeyword(keyword);

        validatePageable(pageable);

        return caseRepository
                .findByTitleContainingIgnoreCaseOrSummaryContainingIgnoreCase(
                        normalizedKeyword,
                        normalizedKeyword,
                        pageable
                );
    }

    // --------------------------------------------------
    // 9. UPDATE CASE DETAILS
    // --------------------------------------------------

    @Transactional
    public SafeguardingCase updateCaseDetails(
            UUID caseId,
            String title,
            String summary) {

        validateId(caseId);

        String normalizedTitle =
                normalizeTitle(title);

        String normalizedSummary =
                normalizeSummary(summary);

        SafeguardingCase safeguardingCase = findById(caseId);

        safeguardingCase.setTitle(normalizedTitle);
        safeguardingCase.setSummary(normalizedSummary);

        return caseRepository.save(safeguardingCase);
    }

    // --------------------------------------------------
    // 10. UPDATE CASE STATUS
    // --------------------------------------------------

    @Transactional
    public SafeguardingCase updateCaseStatus(
            UUID caseId,
            CaseStatus newStatus) {

        validateId(caseId);
        validateStatus(newStatus);

        SafeguardingCase safeguardingCase = findById(caseId);

        safeguardingCase.setStatus(newStatus);

        return caseRepository.save(safeguardingCase);
    }

    // --------------------------------------------------
    // 11. CHECK CASE REFERENCE
    // --------------------------------------------------

    public boolean caseReferenceExists(String caseReference) {

        String normalizedReference =
                normalizeCaseReference(caseReference);

        return caseRepository.existsByCaseReference(
                normalizedReference
        );
    }

    // --------------------------------------------------
    // 12. COUNT CASES BY STATUS
    // --------------------------------------------------

    public long countCasesByStatus(CaseStatus status) {

        validateStatus(status);

        return caseRepository.countByStatus(status);
    }

    // --------------------------------------------------
    // 13. COUNT ALL CASES
    // --------------------------------------------------

    public long countAllCases() {

        return caseRepository.count();
    }

    /**
     * Generates a unique human-readable case reference (e.g., BDU-CASE-2026-A1B2C3D4).
     */
    public String generateUniqueCaseReference() {
        String year = String.valueOf(Year.now().getValue());
        for (int attempt = 0; attempt < 10; attempt++) {
            String suffix = UUID.randomUUID().toString()
                    .replace("-", "")
                    .substring(0, 8)
                    .toUpperCase();
            String candidate = "BDU-CASE-" + year + "-" + suffix;
            if (!caseRepository.existsByCaseReference(candidate)) {
                return candidate;
            }
        }
        return "BDU-CASE-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
    }

    /**
     * Retrieves cases actively assigned to the given officer.
     */
    public Page<SafeguardingCase> getAssignedCasesForUser(UUID userId, Pageable pageable) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID is required.");
        }
        validatePageable(pageable);
        if (caseAssignmentRepository == null) {
            throw new IllegalStateException("Case assignment repository is not configured.");
        }
        return caseAssignmentRepository.findActiveAssignedCasesByUserId(userId, pageable);
    }

    // --------------------------------------------------
    // NORMALIZATION AND VALIDATION METHODS
    // --------------------------------------------------

    private String normalizeCaseReference(String caseReference) {

        if (caseReference == null || caseReference.isBlank()) {
            throw new IllegalArgumentException(
                    "Case reference is required."
            );
        }

        String normalized = caseReference.trim();

        if (normalized.length() > MAX_REFERENCE_LENGTH) {
            throw new IllegalArgumentException(
                    "Case reference must not exceed "
                            + MAX_REFERENCE_LENGTH + " characters."
            );
        }

        return normalized;
    }

    private String normalizeTitle(String title) {

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "Case title is required."
            );
        }

        String normalized = title.trim();

        if (normalized.length() > MAX_TITLE_LENGTH) {
            throw new IllegalArgumentException(
                    "Case title must not exceed "
                            + MAX_TITLE_LENGTH + " characters."
            );
        }

        return normalized;
    }

    private String normalizeSummary(String summary) {

        if (summary == null || summary.isBlank()) {
            return null;
        }

        String normalized = summary.trim();

        if (normalized.length() > MAX_SUMMARY_LENGTH) {
            throw new IllegalArgumentException(
                    "Case summary must not exceed "
                            + MAX_SUMMARY_LENGTH + " characters."
            );
        }

        return normalized;
    }

    private String normalizeSearchKeyword(String keyword) {

        if (keyword == null || keyword.isBlank()) {
            throw new IllegalArgumentException(
                    "Search keyword is required."
            );
        }

        String normalized = keyword.trim();

        if (normalized.length() < MIN_SEARCH_LENGTH) {
            throw new IllegalArgumentException(
                    "Search keyword must contain at least "
                            + MIN_SEARCH_LENGTH + " characters."
            );
        }

        return normalized;
    }

    private void validateId(UUID caseId) {

        if (caseId == null) {
            throw new IllegalArgumentException(
                    "Case ID is required."
            );
        }
    }

    private void validateStatus(CaseStatus status) {

        if (status == null) {
            throw new IllegalArgumentException(
                    "Case status is required."
            );
        }
    }

    private void validatePageable(Pageable pageable) {

        if (pageable == null) {
            throw new IllegalArgumentException(
                    "Pagination information is required."
            );
        }
    }
}