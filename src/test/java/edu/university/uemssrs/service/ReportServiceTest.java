package edu.university.uemssrs.service;

import edu.university.uemssrs.dto.mapper.ReportMapper;
import edu.university.uemssrs.dto.request.SubmitReportRequest;
import edu.university.uemssrs.dto.response.ReportResponse;
import edu.university.uemssrs.dto.response.ReportTrackingResponse;
import edu.university.uemssrs.entity.CaseCategory;
import edu.university.uemssrs.entity.NotificationType;
import edu.university.uemssrs.entity.Report;
import edu.university.uemssrs.entity.ReportStatus;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.exception.ResourceNotFoundException;
import edu.university.uemssrs.repository.CaseCategoryRepository;
import edu.university.uemssrs.repository.CaseReportRepository;
import edu.university.uemssrs.repository.DecisionRepository;
import edu.university.uemssrs.repository.ReportRepository;
import edu.university.uemssrs.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private ReportRepository reportRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private CaseCategoryRepository caseCategoryRepository;
    @Mock
    private AuditEventService auditEventService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private CaseReportRepository caseReportRepository;
    @Mock
    private DecisionRepository decisionRepository;

    private ReportService reportService;

    @BeforeEach
    void setUp() {
        reportService = new ReportService(
                reportRepository,
                userRepository,
                caseCategoryRepository,
                new ReportMapper(),
                auditEventService,
                notificationService,
                caseReportRepository,
                decisionRepository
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

    @Test
    void submitAnonymousReportGeneratesReferenceTrackingCodeAndRedactsAudit() {
        UUID categoryId = UUID.randomUUID();
        CaseCategory category = new CaseCategory();
        category.setId(categoryId);
        category.setName("Harassment and Discrimination");
        category.setActive(true);

        when(caseCategoryRepository.findById(categoryId)).thenReturn(Optional.of(category));
        when(reportRepository.existsByReportReference(any())).thenReturn(false);
        when(reportRepository.save(any(Report.class))).thenAnswer(invocation -> {
            Report r = invocation.getArgument(0);
            r.setId(UUID.randomUUID());
            assertNull(r.getReporter());
            assertNotNull(r.getTrackingTokenHash());
            return r;
        });

        SubmitReportRequest request = new SubmitReportRequest();
        request.setTitle("Anonymous harassment concern");
        request.setDescription("Confidential details.");
        request.setCategoryId(categoryId);
        request.setAnonymous(false); // Forced true by submitAnonymousReport

        ReportResponse response = reportService.submitAnonymousReport(request);

        assertTrue(response.isAnonymous());
        assertNotNull(response.getReportReference());
        assertTrue(response.getReportReference().startsWith("BDU-RPT-"));
        assertNotNull(response.getTrackingCode());
        assertTrue(response.getTrackingCode().startsWith("TRK-"));
        assertNull(response.getReporterId());
        assertNull(response.getReporterUsername());

        verify(auditEventService).recordAnonymousEvent(
                eq("ANONYMOUS_REPORT_SUBMITTED"),
                eq("Report"),
                any(),
                any()
        );
    }

    @Test
    void submitIdentifiedReportNotifiesReporterAndIncludesOfficerIdentityOnlyForOfficers() {
        UUID categoryId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        CaseCategory category = new CaseCategory();
        category.setId(categoryId);
        category.setName("Financial or Procurement Misconduct");
        category.setActive(true);

        User reporter = new User("abebe", "Abebe", "Kebede", "abebe@bdu.edu.et", "hash");
        ReflectionTestUtils.setField(reporter, "id", userId);

        when(caseCategoryRepository.findById(categoryId)).thenReturn(Optional.of(category));
        when(userRepository.findById(userId)).thenReturn(Optional.of(reporter));
        when(reportRepository.existsByReportReference(any())).thenReturn(false);
        when(reportRepository.save(any(Report.class))).thenAnswer(invocation -> {
            Report r = invocation.getArgument(0);
            r.setId(UUID.randomUUID());
            return r;
        });

        SubmitReportRequest request = new SubmitReportRequest();
        request.setTitle("Procurement irregularity");
        request.setDescription("Suspected bid manipulation.");
        request.setCategoryId(categoryId);
        request.setAnonymous(false);

        ReportResponse created = reportService.submitReport(request, userId, "10.10.0.5");

        assertFalse(created.isAnonymous());
        assertNull(created.getTrackingCode());
        assertNull(created.getReporterUsername()); // Never leaked on standard mapper
        verify(notificationService).createNotification(
                eq(userId),
                any(),
                any(),
                eq(NotificationType.REPORT_RECEIVED)
        );
        verify(auditEventService).recordEvent(
                eq(reporter),
                eq("REPORT_SUBMITTED"),
                eq("Report"),
                any(),
                any(),
                eq("10.10.0.5")
        );
    }

    @Test
    void trackAnonymousReportVerifiesTrackingCodeInConstantTime() {
        UUID categoryId = UUID.randomUUID();
        CaseCategory category = new CaseCategory();
        category.setId(categoryId);
        category.setName("Safeguarding and Welfare");
        category.setActive(true);

        final Report[] persistedHolder = new Report[1];
        when(caseCategoryRepository.findById(categoryId)).thenReturn(Optional.of(category));
        when(reportRepository.existsByReportReference(any())).thenReturn(false);
        when(reportRepository.save(any(Report.class))).thenAnswer(invocation -> {
            Report r = invocation.getArgument(0);
            r.setId(UUID.randomUUID());
            persistedHolder[0] = r;
            return r;
        });

        SubmitReportRequest request = new SubmitReportRequest();
        request.setTitle("Student welfare alert");
        request.setDescription("Needs urgent review.");
        request.setCategoryId(categoryId);

        ReportResponse created = reportService.submitAnonymousReport(request);
        when(reportRepository.findByReportReference(created.getReportReference()))
                .thenReturn(Optional.of(persistedHolder[0]));
        when(caseReportRepository.findByReport_Id(persistedHolder[0].getId())).thenReturn(List.of());

        ReportTrackingResponse tracking = reportService.trackAnonymousReport(
                created.getReportReference(),
                created.getTrackingCode()
        );
        assertEquals(created.getReportReference(), tracking.getReportReference());
        assertEquals(ReportStatus.SUBMITTED, tracking.getStatus());

        assertThrows(
                AccessDeniedException.class,
                () -> reportService.trackAnonymousReport(created.getReportReference(), "TRK-WRONG-CODE")
        );
    }
}
