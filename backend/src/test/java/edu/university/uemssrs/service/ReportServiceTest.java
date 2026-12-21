package edu.university.uemssrs.service;

import edu.university.uemssrs.dto.mapper.ReportMapper;
import edu.university.uemssrs.dto.request.SubmitReportRequest;
import edu.university.uemssrs.dto.response.ReportResponse;
import edu.university.uemssrs.entity.CaseCategory;
import edu.university.uemssrs.entity.Report;
import edu.university.uemssrs.entity.ReportStatus;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.exception.ResourceNotFoundException;
import edu.university.uemssrs.repository.CaseCategoryRepository;
import edu.university.uemssrs.repository.ReportRepository;
import edu.university.uemssrs.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private ReportRepository reportRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private CaseCategoryRepository caseCategoryRepository;

    private ReportService reportService;

    @BeforeEach
    void setUp() {
        reportService = new ReportService(
                reportRepository,
                userRepository,
                caseCategoryRepository,
                new ReportMapper()
        );
    }

    @Test
    void submitAnonymousReportOmitsReporterAndReturnsDto() {
        UUID categoryId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        CaseCategory category = new CaseCategory();
        category.setId(categoryId);
        category.setName("Academic Integrity");
        category.setActive(true);

        when(caseCategoryRepository.findById(categoryId)).thenReturn(Optional.of(category));
        when(reportRepository.save(any(Report.class))).thenAnswer(invocation -> {
            Report r = invocation.getArgument(0);
            r.setId(UUID.randomUUID());
            return r;
        });

        SubmitReportRequest request = new SubmitReportRequest();
        request.setTitle("Exam concern");
        request.setDescription("Details of the concern.");
        request.setCategoryId(categoryId);
        request.setAnonymous(true);

        ReportResponse response = reportService.submitReport(request, userId);

        assertNotNull(response.getId());
        assertTrue(response.isAnonymous());
        assertEquals("Academic Integrity", response.getCategoryName());
        assertEquals(ReportStatus.SUBMITTED, response.getStatus());
    }

    @Test
    void getReportResponseForUserRejectsNonOwnerNonStaff() {
        UUID reportId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        UUID otherUserId = UUID.randomUUID();

        User owner = new User("owner", "First", "Last", "owner@university.edu", "hash");
        ReflectionTestUtils.setField(owner, "id", ownerId);

        CaseCategory category = new CaseCategory();
        category.setId(UUID.randomUUID());
        category.setName("Safety");

        Report report = new Report();
        report.setId(reportId);
        report.setTitle("Lab issue");
        report.setDescription("Broken fume hood.");
        report.setReporter(owner);
        report.setCategory(category);

        when(reportRepository.findById(reportId)).thenReturn(Optional.of(report));

        assertThrows(
                AccessDeniedException.class,
                () -> reportService.getReportResponseForUser(reportId, otherUserId, false)
        );

        ReportResponse staffView = reportService.getReportResponseForUser(reportId, otherUserId, true);
        assertEquals("Lab issue", staffView.getTitle());
    }

    @Test
    void getReportResponseForUserThrowsNotFoundWhenMissing() {
        UUID reportId = UUID.randomUUID();
        when(reportRepository.findById(reportId)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> reportService.getReportResponseForUser(reportId, UUID.randomUUID(), false)
        );
    }
}
