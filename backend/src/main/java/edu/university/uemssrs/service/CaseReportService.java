package edu.university.uemssrs.service;

import edu.university.uemssrs.entity.CaseReport;
import edu.university.uemssrs.entity.SafeguardingCase;
import edu.university.uemssrs.entity.Report;
import edu.university.uemssrs.entity.User;

import edu.university.uemssrs.repository.CaseReportRepository;
import edu.university.uemssrs.repository.SafeguardingCaseRepository;
import edu.university.uemssrs.repository.ReportRepository;
import edu.university.uemssrs.repository.UserRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class CaseReportService {

    private final CaseReportRepository caseReportRepository;
    private final SafeguardingCaseRepository caseRepository;
    private final ReportRepository reportRepository;
    private final UserRepository userRepository;

    public CaseReportService(
            CaseReportRepository caseReportRepository,
            SafeguardingCaseRepository caseRepository,
            ReportRepository reportRepository,
            UserRepository userRepository
    ) {
        this.caseReportRepository = caseReportRepository;
        this.caseRepository = caseRepository;
        this.reportRepository = reportRepository;
        this.userRepository = userRepository;
    }

    // --------------------------------------------------
    // 1. LINK A REPORT TO A SAFEGUARDING CASE
    // --------------------------------------------------

    @Transactional
    public CaseReport linkReportToCase(
            UUID caseId,
            UUID reportId,
            UUID linkedById,
            String linkingReason
    ) {

        validateId(caseId, "Case ID");
        validateId(reportId, "Report ID");
        validateId(linkedById, "Linking user ID");
        validateLinkingReason(linkingReason);

        SafeguardingCase safeguardingCase = caseRepository
                .findById(caseId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Safeguarding case not found."
                ));

        Report report = reportRepository
                .findById(reportId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Report not found."
                ));

        User linkedBy = userRepository
                .findById(linkedById)
                .orElseThrow(() -> new IllegalArgumentException(
                        "User responsible for linking was not found."
                ));

        boolean alreadyLinked =
                caseReportRepository
                        .existsBySafeguardingCase_IdAndReport_Id(
                                caseId,
                                reportId
                        );

        if (alreadyLinked) {
            throw new IllegalStateException(
                    "This report is already linked to this safeguarding case."
            );
        }

        CaseReport caseReport = new CaseReport();

        caseReport.setSafeguardingCase(safeguardingCase);
        caseReport.setReport(report);
        caseReport.setLinkedBy(linkedBy);
        caseReport.setLinkingReason(linkingReason.trim());

        return caseReportRepository.save(caseReport);
    }

    // --------------------------------------------------
    // 2. FIND CASE-REPORT LINK BY ID
    // --------------------------------------------------

    public CaseReport findById(UUID caseReportId) {

        validateId(caseReportId, "Case-report link ID");

        return caseReportRepository.findById(caseReportId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Case-report relationship not found."
                ));
    }

    // --------------------------------------------------
    // 3. GET ALL REPORTS LINKED TO A CASE
    // --------------------------------------------------

    public List<CaseReport> getReportsLinkedToCase(UUID caseId) {

        validateId(caseId, "Case ID");

        return caseReportRepository
                .findBySafeguardingCase_Id(caseId);
    }

    // --------------------------------------------------
    // 4. GET ALL CASES ASSOCIATED WITH A REPORT
    // --------------------------------------------------

    public List<CaseReport> getCasesAssociatedWithReport(UUID reportId) {

        validateId(reportId, "Report ID");

        return caseReportRepository
                .findByReport_Id(reportId);
    }

    // --------------------------------------------------
    // 5. FIND A SPECIFIC CASE-REPORT RELATIONSHIP
    // --------------------------------------------------

    public CaseReport findCaseReportLink(
            UUID caseId,
            UUID reportId
    ) {

        validateId(caseId, "Case ID");
        validateId(reportId, "Report ID");

        return caseReportRepository
                .findBySafeguardingCase_IdAndReport_Id(
                        caseId,
                        reportId
                )
                .orElseThrow(() -> new IllegalArgumentException(
                        "The report is not linked to this case."
                ));
    }

    // --------------------------------------------------
    // 6. GET REPORT LINKS CREATED BY A USER
    // --------------------------------------------------

    public Page<CaseReport> getLinksCreatedByUser(
            UUID userId,
            Pageable pageable
    ) {

        validateId(userId, "User ID");
        validatePageable(pageable);

        return caseReportRepository
                .findByLinkedBy_IdOrderByLinkedAtDesc(
                        userId,
                        pageable
                );
    }

    // --------------------------------------------------
    // 7. GET CASE REPORT-LINK HISTORY
    // --------------------------------------------------

    public Page<CaseReport> getCaseReportHistory(
            UUID caseId,
            Pageable pageable
    ) {

        validateId(caseId, "Case ID");
        validatePageable(pageable);

        return caseReportRepository
                .findBySafeguardingCase_IdOrderByLinkedAtDesc(
                        caseId,
                        pageable
                );
    }

    // --------------------------------------------------
    // 8. GET REPORT LINK HISTORY
    // --------------------------------------------------

    public Page<CaseReport> getReportLinkHistory(
            UUID reportId,
            Pageable pageable
    ) {

        validateId(reportId, "Report ID");
        validatePageable(pageable);

        return caseReportRepository
                .findByReport_IdOrderByLinkedAtDesc(
                        reportId,
                        pageable
                );
    }

    // --------------------------------------------------
    // 9. CHECK WHETHER A REPORT IS LINKED TO A CASE
    // --------------------------------------------------

    public boolean isReportLinkedToCase(
            UUID caseId,
            UUID reportId
    ) {

        validateId(caseId, "Case ID");
        validateId(reportId, "Report ID");

        return caseReportRepository
                .existsBySafeguardingCase_IdAndReport_Id(
                        caseId,
                        reportId
                );
    }

    // --------------------------------------------------
    // 10. COUNT REPORTS LINKED TO A CASE
    // --------------------------------------------------

    public long countReportsLinkedToCase(UUID caseId) {

        validateId(caseId, "Case ID");

        return caseReportRepository
                .countBySafeguardingCase_Id(caseId);
    }

    // --------------------------------------------------
    // 11. COUNT CASES ASSOCIATED WITH A REPORT
    // --------------------------------------------------

    public long countCasesAssociatedWithReport(UUID reportId) {

        validateId(reportId, "Report ID");

        return caseReportRepository
                .countByReport_Id(reportId);
    }

    // --------------------------------------------------
    // 12. GET ALL CASE-REPORT RELATIONSHIPS
    // --------------------------------------------------

    public Page<CaseReport> getAllCaseReportLinks(
            Pageable pageable
    ) {

        validatePageable(pageable);

        return caseReportRepository
                .findAllByOrderByLinkedAtDesc(pageable);
    }

    // --------------------------------------------------
    // VALIDATION METHODS
    // --------------------------------------------------

    private void validateId(UUID id, String fieldName) {

        if (id == null) {
            throw new IllegalArgumentException(
                    fieldName + " is required."
            );
        }
    }

    private void validateLinkingReason(String linkingReason) {

        if (linkingReason == null || linkingReason.isBlank()) {
            throw new IllegalArgumentException(
                    "A reason for linking the report is required."
            );
        }

        if (linkingReason.trim().length() > 1000) {
            throw new IllegalArgumentException(
                    "Linking reason must not exceed 1000 characters."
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