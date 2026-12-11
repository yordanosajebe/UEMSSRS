package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.CaseCategory;
import edu.university.uemssrs.entity.Report;
import edu.university.uemssrs.entity.ReportStatus;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.repository.ReportRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class ReportRepositoryTests {

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private EntityManager entityManager;

    private User reporterOne;
    private User reporterTwo;

    private CaseCategory categoryOne;
    private CaseCategory categoryTwo;

    private Report reportOne;
    private Report reportTwo;
    private Report reportThree;
    private Report reportFour;
    private Report reportFive;

    @BeforeEach
    void setUp() {

        String unique = UUID.randomUUID().toString();

        // Create users
        reporterOne = new User(
                "reporter_one_" + unique,
                "John",
                "Doe",
                "john_" + unique + "@example.com",
                "testPasswordHash"
        );

        reporterTwo = new User(
                "reporter_two_" + unique,
                "Jane",
                "Smith",
                "jane_" + unique + "@example.com",
                "testPasswordHash"
        );

        entityManager.persist(reporterOne);
        entityManager.persist(reporterTwo);

        // Create categories
        categoryOne = new CaseCategory();
        categoryOne.setName("Safety " + unique);
        categoryOne.setDescription("Safety-related reports.");

        categoryTwo = new CaseCategory();
        categoryTwo.setName("Harassment " + unique);
        categoryTwo.setDescription("Harassment-related reports.");

        entityManager.persist(categoryOne);
        entityManager.persist(categoryTwo);

        // Report 1: SUBMITTED, identified reporter, category one
        reportOne = createReport(
                "Library lighting concern",
                "Broken lights in the university library.",
                false,
                ReportStatus.SUBMITTED,
                reporterOne,
                categoryOne
        );

        // Report 2: UNDER_REVIEW, identified reporter, category two
        reportTwo = createReport(
                "Student safety concern",
                "Library access issue requiring investigation.",
                false,
                ReportStatus.UNDER_REVIEW,
                reporterOne,
                categoryTwo
        );

        // Report 3: ACCEPTED, second reporter, category one
        reportThree = createReport(
                "Campus security improvement",
                "Security procedures need improvement.",
                false,
                ReportStatus.ACCEPTED,
                reporterTwo,
                categoryOne
        );

        // Report 4: REFERRED, anonymous, category two
        reportFour = createReport(
                "Anonymous harassment report",
                "An anonymous report requiring referral.",
                true,
                ReportStatus.REFERRED,
                null,
                categoryTwo
        );

        // Report 5: SUBMITTED, anonymous, category one
        reportFive = createReport(
                "Anonymous campus concern",
                "A concern submitted without identifying the reporter.",
                true,
                ReportStatus.SUBMITTED,
                null,
                categoryOne
        );

        entityManager.flush();
    }

    /**
     * Helper method for creating and persisting reports.
     */
    private Report createReport(
            String title,
            String description,
            boolean anonymous,
            ReportStatus status,
            User reporter,
            CaseCategory category
    ) {

        Report report = new Report();

        report.setTitle(title);
        report.setDescription(description);
        report.setAnonymous(anonymous);
        report.setStatus(status);
        report.setReporter(reporter);
        report.setCategory(category);

        entityManager.persist(report);

        return report;
    }

    // 1. Test retrieving all reports, newest first
    @Test
    void findAllByOrderBySubmittedAtDescShouldReturnAllReports() {

        Page<Report> result =
                reportRepository.findAllByOrderBySubmittedAtDesc(
                        PageRequest.of(0, 10)
                );

        assertEquals(5, result.getTotalElements());
        assertEquals(5, result.getContent().size());
    }

    // 2. Test retrieving reports by status
    @Test
    void findByStatusOrderBySubmittedAtDescShouldReturnMatchingReports() {

        Page<Report> result =
                reportRepository.findByStatusOrderBySubmittedAtDesc(
                        ReportStatus.SUBMITTED,
                        PageRequest.of(0, 10)
                );

        assertEquals(2, result.getTotalElements());

        assertTrue(
                result.getContent().stream()
                        .allMatch(report ->
                                report.getStatus() == ReportStatus.SUBMITTED)
        );
    }

    // 3. Test retrieving reports by category
    @Test
    void findByCategoryIdOrderBySubmittedAtDescShouldReturnMatchingReports() {

        Page<Report> result =
                reportRepository.findByCategory_IdOrderBySubmittedAtDesc(
                        categoryOne.getId(),
                        PageRequest.of(0, 10)
                );

        assertEquals(3, result.getTotalElements());

        assertTrue(
                result.getContent().stream()
                        .allMatch(report ->
                                report.getCategory().getId()
                                        .equals(categoryOne.getId()))
        );
    }

    // 4. Test retrieving reports by category and status
    @Test
    void findByCategoryIdAndStatusOrderBySubmittedAtDescShouldReturnMatchingReports() {

        Page<Report> result =
                reportRepository
                        .findByCategory_IdAndStatusOrderBySubmittedAtDesc(
                                categoryOne.getId(),
                                ReportStatus.SUBMITTED,
                                PageRequest.of(0, 10)
                        );

        assertEquals(2, result.getTotalElements());

        assertTrue(
                result.getContent().stream()
                        .allMatch(report ->
                                report.getCategory().getId()
                                        .equals(categoryOne.getId())
                                        && report.getStatus()
                                        == ReportStatus.SUBMITTED)
        );
    }

    // 5. Test retrieving reports by reporter
    @Test
    void findByReporterIdOrderBySubmittedAtDescShouldReturnReporterReports() {

        Page<Report> result =
                reportRepository.findByReporter_IdOrderBySubmittedAtDesc(
                        reporterOne.getId(),
                        PageRequest.of(0, 10)
                );

        assertEquals(2, result.getTotalElements());

        assertTrue(
                result.getContent().stream()
                        .allMatch(report ->
                                report.getReporter().getId()
                                        .equals(reporterOne.getId()))
        );
    }

    // 6. Test retrieving anonymous reports
    @Test
    void findByAnonymousTrueOrderBySubmittedAtDescShouldReturnAnonymousReports() {

        Page<Report> result =
                reportRepository.findByAnonymousTrueOrderBySubmittedAtDesc(
                        PageRequest.of(0, 10)
                );

        assertEquals(2, result.getTotalElements());

        assertTrue(
                result.getContent().stream()
                        .allMatch(Report::isAnonymous)
        );
    }

    // 7. Test searching reports by title or description
    @Test
    void findByTitleContainingIgnoreCaseOrDescriptionContainingIgnoreCaseShouldFindMatchingReports() {

        Page<Report> result =
                reportRepository
                        .findByTitleContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
                                "library",
                                "library",
                                PageRequest.of(0, 10)
                        );

        assertEquals(2, result.getTotalElements());
    }

    // 8. Test retrieving reports by status as a list
    @Test
    void findByStatusShouldReturnMatchingReports() {

        var result =
                reportRepository.findByStatus(ReportStatus.SUBMITTED);

        assertEquals(2, result.size());

        assertTrue(
                result.stream()
                        .allMatch(report ->
                                report.getStatus() == ReportStatus.SUBMITTED)
        );
    }

    // 9. Test checking whether a report belongs to a reporter
    @Test
    void existsByIdAndReporterIdShouldReturnCorrectResult() {

        boolean exists =
                reportRepository.existsByIdAndReporter_Id(
                        reportOne.getId(),
                        reporterOne.getId()
                );

        boolean doesNotExist =
                reportRepository.existsByIdAndReporter_Id(
                        reportOne.getId(),
                        reporterTwo.getId()
                );

        assertTrue(exists);
        assertFalse(doesNotExist);
    }

    // 10. Test finding a report by ID and reporter
    @Test
    void findByIdAndReporterIdShouldReturnCorrectReport() {

        var result =
                reportRepository.findByIdAndReporter_Id(
                        reportOne.getId(),
                        reporterOne.getId()
                );

        assertTrue(result.isPresent());
        assertEquals(reportOne.getId(), result.get().getId());

        var wrongReporterResult =
                reportRepository.findByIdAndReporter_Id(
                        reportOne.getId(),
                        reporterTwo.getId()
                );

        assertTrue(wrongReporterResult.isEmpty());
    }

    // 11. Test counting reports by status
    @Test
    void countByStatusShouldReturnCorrectCount() {

        long count =
                reportRepository.countByStatus(
                        ReportStatus.SUBMITTED
                );

        assertEquals(2, count);
    }

    // 12. Test counting anonymous reports
    @Test
    void countByAnonymousTrueShouldReturnCorrectCount() {

        long count =
                reportRepository.countByAnonymousTrue();

        assertEquals(2, count);
    }
}