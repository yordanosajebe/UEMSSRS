package edu.university.uemssrs.api;

import edu.university.uemssrs.config.SecurityConfig;
import edu.university.uemssrs.controller.api.AdminUserApiController;
import edu.university.uemssrs.controller.api.AuditApiController;
import edu.university.uemssrs.controller.api.CaseApiController;
import edu.university.uemssrs.controller.api.CaseAssignmentApiController;
import edu.university.uemssrs.controller.api.CategoryApiController;
import edu.university.uemssrs.controller.api.DashboardApiController;
import edu.university.uemssrs.controller.api.DecisionApiController;
import edu.university.uemssrs.controller.api.EvidenceApiController;
import edu.university.uemssrs.controller.api.InvestigationApiController;
import edu.university.uemssrs.controller.api.ReportApiController;
import edu.university.uemssrs.dto.mapper.AuditEventMapper;
import edu.university.uemssrs.dto.mapper.CaseAssignmentMapper;
import edu.university.uemssrs.dto.mapper.CaseCategoryMapper;
import edu.university.uemssrs.dto.mapper.CaseReportMapper;
import edu.university.uemssrs.dto.mapper.CaseStatusHistoryMapper;
import edu.university.uemssrs.dto.mapper.CommunicationMapper;
import edu.university.uemssrs.dto.mapper.DecisionMapper;
import edu.university.uemssrs.dto.mapper.EvidenceMapper;
import edu.university.uemssrs.dto.mapper.InvestigationActivityMapper;
import edu.university.uemssrs.dto.mapper.RoleMapper;
import edu.university.uemssrs.dto.mapper.SafeguardingCaseMapper;
import edu.university.uemssrs.dto.mapper.UserMapper;
import edu.university.uemssrs.dto.mapper.UserRoleMapper;
import edu.university.uemssrs.dto.response.ReportResponse;
import edu.university.uemssrs.dto.response.ReportTrackingResponse;
import edu.university.uemssrs.entity.AuditEvent;
import edu.university.uemssrs.entity.CaseAssignment;
import edu.university.uemssrs.entity.CaseStatus;
import edu.university.uemssrs.entity.Decision;
import edu.university.uemssrs.entity.DecisionType;
import edu.university.uemssrs.entity.Evidence;
import edu.university.uemssrs.entity.InvestigationActivity;
import edu.university.uemssrs.entity.InvestigationActivityType;
import edu.university.uemssrs.entity.Report;
import edu.university.uemssrs.entity.ReportStatus;
import edu.university.uemssrs.entity.Role;
import edu.university.uemssrs.entity.RoleName;
import edu.university.uemssrs.entity.SafeguardingCase;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.exception.ApiExceptionHandler;
import edu.university.uemssrs.security.CaseAccessService;
import edu.university.uemssrs.security.CurrentUserService;
import edu.university.uemssrs.service.AuditEventService;
import edu.university.uemssrs.service.CaseAssignmentService;
import edu.university.uemssrs.service.CaseCategoryService;
import edu.university.uemssrs.service.CaseReportService;
import edu.university.uemssrs.service.CaseStatusHistoryService;
import edu.university.uemssrs.service.CommunicationService;
import edu.university.uemssrs.service.DecisionService;
import edu.university.uemssrs.service.EvidenceService;
import edu.university.uemssrs.service.InvestigationActivityService;
import edu.university.uemssrs.service.NotificationService;
import edu.university.uemssrs.service.ReportService;
import edu.university.uemssrs.service.RoleService;
import edu.university.uemssrs.service.SafeguardingCaseService;
import edu.university.uemssrs.service.UserRoleService;
import edu.university.uemssrs.service.UserService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {
        ReportApiController.class,
        CategoryApiController.class,
        CaseApiController.class,
        CaseAssignmentApiController.class,
        InvestigationApiController.class,
        DecisionApiController.class,
        EvidenceApiController.class,
        AuditApiController.class,
        DashboardApiController.class,
        AdminUserApiController.class
})
@Import({
        SecurityConfig.class,
        ApiExceptionHandler.class,
        CaseAccessService.class,
        SafeguardingCaseMapper.class,
        CaseReportMapper.class,
        CaseStatusHistoryMapper.class,
        CaseAssignmentMapper.class,
        InvestigationActivityMapper.class,
        CommunicationMapper.class,
        DecisionMapper.class,
        EvidenceMapper.class,
        AuditEventMapper.class,
        CaseCategoryMapper.class,
        UserMapper.class,
        RoleMapper.class,
        UserRoleMapper.class
})
class OfficerWorkflowApiTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReportService reportService;
    @MockitoBean
    private CaseCategoryService caseCategoryService;
    @MockitoBean
    private SafeguardingCaseService safeguardingCaseService;
    @MockitoBean
    private CaseReportService caseReportService;
    @MockitoBean
    private CaseStatusHistoryService caseStatusHistoryService;
    @MockitoBean
    private CaseAssignmentService caseAssignmentService;
    @MockitoBean
    private InvestigationActivityService activityService;
    @MockitoBean
    private CommunicationService communicationService;
    @MockitoBean
    private DecisionService decisionService;
    @MockitoBean
    private EvidenceService evidenceService;
    @MockitoBean
    private AuditEventService auditEventService;
    @MockitoBean
    private NotificationService notificationService;
    @MockitoBean
    private UserService userService;
    @MockitoBean
    private RoleService roleService;
    @MockitoBean
    private UserRoleService userRoleService;
    @MockitoBean
    private CurrentUserService currentUserService;

    private User actor;
    private UUID caseId;
    private SafeguardingCase safeguardingCase;

    @BeforeEach
    void setUp() {
        actor = new User("officer1", "Selam", "Tesfaye", "selam@bdu.edu.et", "hash");
        ReflectionTestUtils.setField(actor, "id", UUID.randomUUID());
        when(currentUserService.getRequiredUser(any())).thenReturn(actor);

        caseId = UUID.randomUUID();
        safeguardingCase = new SafeguardingCase();
        safeguardingCase.setId(caseId);
        safeguardingCase.setCaseReference("BDU-CASE-2026-AB12CD34");
        safeguardingCase.setTitle("Harassment Investigation");
        safeguardingCase.setSummary("Summary");
        safeguardingCase.setStatus(CaseStatus.INVESTIGATION);
    }

    @Test
    void anonymousSubmissionAndTrackingWorkWithoutAuthentication() throws Exception {
        UUID categoryId = UUID.randomUUID();
        ReportResponse created = new ReportResponse();
        created.setId(UUID.randomUUID());
        created.setReportReference("BDU-RPT-1234567890");
        created.setTrackingCode("TRK-SECRET123");
        created.setAnonymous(true);
        created.setStatus(ReportStatus.SUBMITTED);
        when(reportService.submitAnonymousReport(any())).thenReturn(created);

        String payload = """
                {
                  "title": "Anonymous corruption concern",
                  "description": "Suspected procurement irregularity.",
                  "anonymous": true,
                  "categoryId": "%s"
                }
                """.formatted(categoryId);

        mockMvc.perform(post("/api/reports/anonymous")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(header().string("Referrer-Policy", "no-referrer"))
                .andExpect(jsonPath("$.reportReference").value("BDU-RPT-1234567890"))
                .andExpect(jsonPath("$.trackingCode").value("TRK-SECRET123"));

        ReportTrackingResponse tracking = new ReportTrackingResponse();
        tracking.setReportReference("BDU-RPT-1234567890");
        tracking.setAnonymous(true);
        tracking.setStatus(ReportStatus.UNDER_REVIEW);
        tracking.setLinkedCases(List.of());
        when(reportService.trackAnonymousReport("BDU-RPT-1234567890", "TRK-SECRET123"))
                .thenReturn(tracking);

        mockMvc.perform(get("/api/reports/track")
                        .param("reference", "BDU-RPT-1234567890")
                        .param("trackingCode", "TRK-SECRET123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNDER_REVIEW"));
    }

    @Test
    @WithMockUser(username = "reporter1", roles = "REPORTER")
    void reporterIsForbiddenFromOfficerCaseAuditAndAdminEndpoints() throws Exception {
        mockMvc.perform(get("/api/reports/all")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/cases")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/cases/" + caseId)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/audit-events")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/users")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/dashboard/officer-summary")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "inv1", roles = "INVESTIGATOR")
    void investigatorCanAccessAssignedCaseOnly() throws Exception {
        when(safeguardingCaseService.findById(caseId)).thenReturn(safeguardingCase);

        // Unassigned -> 403 Forbidden
        when(caseAssignmentService.isUserAssignedToCase(caseId, actor.getId())).thenReturn(false);
        mockMvc.perform(get("/api/cases/" + caseId))
                .andExpect(status().isForbidden());

        // Assigned -> 200 OK & can record investigation activity
        when(caseAssignmentService.isUserAssignedToCase(caseId, actor.getId())).thenReturn(true);
        mockMvc.perform(get("/api/cases/" + caseId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.caseReference").value("BDU-CASE-2026-AB12CD34"));

        InvestigationActivity activity = new InvestigationActivity();
        ReflectionTestUtils.setField(activity, "id", UUID.randomUUID());
        activity.setSafeguardingCase(safeguardingCase);
        activity.setPerformedBy(actor);
        activity.setActivityType(InvestigationActivityType.INTERVIEW);
        activity.setDescription("Interviewed witness A.");
        activity.setActivityDate(OffsetDateTime.now());
        when(activityService.recordActivity(eq(caseId), eq(actor.getId()), eq(InvestigationActivityType.INTERVIEW), any(), any(), any()))
                .thenReturn(activity);

        String activityPayload = """
                {
                  "activityType": "INTERVIEW",
                  "description": "Interviewed witness A.",
                  "outcomeNotes": "Statement documented."
                }
                """;
        mockMvc.perform(post("/api/cases/" + caseId + "/activities")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(activityPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.activityType").value("INTERVIEW"));

        // Investigator cannot record formal decision -> 403 Forbidden
        mockMvc.perform(post("/api/cases/" + caseId + "/decisions")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decisionType\":\"RESOLVED\",\"rationale\":\"Done\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "manager1", roles = "CASE_MANAGER")
    void caseManagerCanAssignOfficerAndUploadEvidence() throws Exception {
        UUID assigneeId = UUID.randomUUID();
        UUID roleId = UUID.randomUUID();
        User assignee = new User("inv1", "Dawit", "Bekele", "dawit@bdu.edu.et", "hash");
        ReflectionTestUtils.setField(assignee, "id", assigneeId);
        Role invRole = new Role(RoleName.INVESTIGATOR, "Investigator");
        ReflectionTestUtils.setField(invRole, "id", roleId);

        CaseAssignment assignment = new CaseAssignment();
        assignment.setId(UUID.randomUUID());
        assignment.setSafeguardingCase(safeguardingCase);
        assignment.setAssignedUser(assignee);
        assignment.setAssignedBy(actor);
        assignment.setRole(invRole);
        assignment.setActive(true);

        when(caseAssignmentService.assignCase(eq(caseId), eq(assigneeId), eq(actor.getId()), eq(roleId), any()))
                .thenReturn(assignment);

        String assignBody = """
                {
                  "assignedUserId": "%s",
                  "roleId": "%s",
                  "assignmentReason": "Lead safeguarding investigator"
                }
                """.formatted(assigneeId, roleId);

        mockMvc.perform(post("/api/cases/" + caseId + "/assignments")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.assignedUsername").value("inv1"))
                .andExpect(jsonPath("$.roleName").value("INVESTIGATOR"));

        Evidence evidence = new Evidence();
        ReflectionTestUtils.setField(evidence, "id", UUID.randomUUID());
        evidence.setSafeguardingCase(safeguardingCase);
        evidence.setUploadedBy(actor);
        evidence.setOriginalFileName("evidence.pdf");
        evidence.setContentType("application/pdf");
        evidence.setFileSize(128L);
        evidence.setFileChecksum("abc123checksum");
        when(evidenceService.attachCaseEvidence(eq(caseId), eq(actor.getId()), any(), eq("Intake attachment")))
                .thenReturn(evidence);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "evidence.pdf",
                "application/pdf",
                "pdf-bytes".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/api/cases/" + caseId + "/evidence")
                        .file(file)
                        .param("description", "Intake attachment")
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.originalFileName").value("evidence.pdf"))
                .andExpect(jsonPath("$.fileChecksum").value("abc123checksum"));
    }

    @Test
    @WithMockUser(username = "authority1", roles = "DECISION_AUTHORITY")
    void decisionAuthorityCanRecordFormalDecision() throws Exception {
        Decision decision = new Decision();
        ReflectionTestUtils.setField(decision, "id", UUID.randomUUID());
        decision.setSafeguardingCase(safeguardingCase);
        decision.setDecidedBy(actor);
        decision.setDecisionType(DecisionType.RESOLVED);
        decision.setDecisionReference("BDU-DEC-2026-001");
        decision.setRationale("Policy violation substantiated and corrective action ordered.");

        when(decisionService.recordDecision(eq(caseId), eq(actor.getId()), eq(DecisionType.RESOLVED), any(), any(), any()))
                .thenReturn(decision);
        when(caseReportService.getReportsLinkedToCase(caseId)).thenReturn(List.of());

        String decisionPayload = """
                {
                  "decisionType": "RESOLVED",
                  "rationale": "Policy violation substantiated and corrective action ordered.",
                  "decisionReference": "BDU-DEC-2026-001"
                }
                """;
        mockMvc.perform(post("/api/cases/" + caseId + "/decisions")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(decisionPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.decisionReference").value("BDU-DEC-2026-001"))
                .andExpect(jsonPath("$.decisionType").value("RESOLVED"));
    }

    @Test
    @WithMockUser(username = "auditor1", roles = "AUDITOR")
    void auditorCanReadAuditLogsButCannotDownloadRawEvidenceFiles() throws Exception {
        AuditEvent event = new AuditEvent();
        ReflectionTestUtils.setField(event, "id", UUID.randomUUID());
        event.setAction("CASE_CREATED");
        event.setEntityType("SafeguardingCase");
        event.setEntityId(caseId.toString());
        when(auditEventService.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(event)));

        mockMvc.perform(get("/api/audit-events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].action").value("CASE_CREATED"));

        UUID evidenceId = UUID.randomUUID();
        Evidence evidence = new Evidence();
        ReflectionTestUtils.setField(evidence, "id", evidenceId);
        evidence.setSafeguardingCase(safeguardingCase);
        evidence.setOriginalFileName("secret.pdf");
        evidence.setContentType("application/pdf");
        when(evidenceService.findById(evidenceId)).thenReturn(evidence);
        when(evidenceService.loadEvidenceResource(evidence)).thenReturn(new ByteArrayResource(new byte[]{1, 2, 3}));

        // Privacy safeguard: AUDITOR can inspect metadata, but cannot download sensitive raw evidence attachments
        mockMvc.perform(get("/api/evidence/" + evidenceId))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/evidence/" + evidenceId + "/download"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "intake1", roles = "INTAKE_OFFICER")
    void intakeOfficerCanUpdateReportStatus() throws Exception {
        UUID reportId = UUID.randomUUID();
        ReportResponse updated = new ReportResponse();
        updated.setId(reportId);
        updated.setReportReference("BDU-RPT-1122334455");
        updated.setStatus(ReportStatus.UNDER_REVIEW);

        when(reportService.updateReportStatusForOfficer(
                eq(reportId),
                eq(ReportStatus.UNDER_REVIEW),
                eq("Assigned to intake review"),
                eq(actor.getId()),
                any()
        )).thenReturn(updated);

        String body = """
                {
                  "newStatus": "UNDER_REVIEW",
                  "changeReason": "Assigned to intake review"
                }
                """;
        mockMvc.perform(patch("/api/reports/" + reportId + "/status")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNDER_REVIEW"));
    }

    @Test
    @WithMockUser(username = "admin1", roles = "SYSTEM_ADMINISTRATOR")
    void reactIntegrationEndpointsWorkForPublicTrackingAndAdminDashboard() throws Exception {
        UUID categoryId = UUID.randomUUID();
        ReportResponse publicCreated = new ReportResponse();
        publicCreated.setId(UUID.randomUUID());
        publicCreated.setReportReference("BDU-RPT-9988776655");
        publicCreated.setTrackingCode("TRK-PUB-CODE123");
        publicCreated.setAnonymous(false);
        publicCreated.setStatus(ReportStatus.SUBMITTED);
        when(reportService.submitPublicReport(any(), any())).thenReturn(publicCreated);

        String publicBody = """
                {
                  "title": "Lab safety hazard",
                  "description": "Unventilated solvent storage in lab.",
                  "anonymous": false,
                  "categoryId": "%s",
                  "priority": "High",
                  "location": "Poly Campus"
                }
                """.formatted(categoryId);

        mockMvc.perform(post("/api/reports/public")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(publicBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reportReference").value("BDU-RPT-9988776655"))
                .andExpect(jsonPath("$.trackingCode").value("TRK-PUB-CODE123"));

        ReportTrackingResponse tracked = new ReportTrackingResponse();
        tracked.setReportReference("BDU-RPT-9988776655");
        tracked.setStatus(ReportStatus.UNDER_REVIEW);
        tracked.setPublicMessage("Your report is currently under initial safeguarding review.");
        tracked.setLinkedCases(List.of());
        tracked.setMessages(List.of());
        when(reportService.trackAnonymousReport("BDU-RPT-9988776655", "TRK-PUB-CODE123"))
                .thenReturn(tracked);
        when(reportService.addTrackingFollowUpMessage("BDU-RPT-9988776655", "TRK-PUB-CODE123", "Added witness time."))
                .thenReturn(tracked);

        mockMvc.perform(post("/api/cases/track")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"caseReference\":\"BDU-RPT-9988776655\",\"trackingSecret\":\"TRK-PUB-CODE123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reportReference").value("BDU-RPT-9988776655"))
                .andExpect(jsonPath("$.status").value("UNDER_REVIEW"));

        mockMvc.perform(post("/api/cases/track/messages")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"caseReference\":\"BDU-RPT-9988776655\",\"trackingSecret\":\"TRK-PUB-CODE123\",\"message\":\"Added witness time.\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reportReference").value("BDU-RPT-9988776655"));

        when(safeguardingCaseService.getAssignedCasesForUser(eq(actor.getId()), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(safeguardingCase)));
        when(caseReportService.getReportsLinkedToCase(caseId)).thenReturn(List.of());

        mockMvc.perform(get("/api/cases/my-assigned"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].caseReference").value("BDU-CASE-2026-AB12CD34"));

        when(reportService.countReportsByStatus(any())).thenReturn(1L);
        when(safeguardingCaseService.countCasesByStatus(any())).thenReturn(2L);
        when(safeguardingCaseService.countAllCases()).thenReturn(6L);

        mockMvc.perform(get("/api/admin/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCases").value(6))
                .andExpect(jsonPath("$.totalReports").value(5));
    }

    @Test
    void unauthenticatedAdminAndProtectedApisReturn401AndMissingCsrfReturns403() throws Exception {
        mockMvc.perform(get("/api/admin/dashboard")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/users")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/roles")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/cases")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/audit-events")).andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/reports/public")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"No CSRF\",\"description\":\"Test description 123456789\",\"anonymous\":true}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "investigator1", roles = "INVESTIGATOR")
    void nonAdminStaffAreForbiddenFromAdminDashboardAndUserManagement() throws Exception {
        mockMvc.perform(get("/api/admin/dashboard")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/users")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/roles")).andExpect(status().isForbidden());
    }
}
