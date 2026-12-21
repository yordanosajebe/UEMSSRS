package edu.university.uemssrs.api;

import edu.university.uemssrs.entity.EmailNotificationLog;
import edu.university.uemssrs.entity.EmailVerificationCode;
import edu.university.uemssrs.entity.SafeguardingCase;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.repository.EmailNotificationLogRepository;
import edu.university.uemssrs.repository.EmailVerificationCodeRepository;
import edu.university.uemssrs.repository.SafeguardingCaseRepository;
import edu.university.uemssrs.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class ReportIntegrationAndEmailFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EmailNotificationLogRepository emailLogRepository;

    @Autowired
    private EmailVerificationCodeRepository verificationCodeRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SafeguardingCaseRepository caseRepository;

    @Test
    void fullReportSubmitEmailNotificationTrackAndOfficerResolutionFlow() throws Exception {
        // 1. Fetch categories publicly
        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").isNotEmpty());

        // 2. Submit report with email as reporter
        String submitPayload = """
                {
                  "title": "Harassment concern at Poly Campus",
                  "category": "Harassment and Discrimination",
                  "priority": "High",
                  "incidentDate": "2026-12-10",
                  "location": "Peda Campus Building 3",
                  "description": "Detailed report describing an ethics and safeguarding incident requiring review.",
                  "anonymous": false,
                  "reporter": {
                    "name": "Selamawit Bekele",
                    "email": "selam.reporter@bdu.edu.et",
                    "phone": "+251911000111",
                    "role": "Student"
                  }
                }
                """;

        MvcResult submitResult = mockMvc.perform(post("/api/reports/public")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(submitPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.caseReference").isNotEmpty())
                .andExpect(jsonPath("$.trackingSecret").isNotEmpty())
                .andExpect(jsonPath("$.hasReporterEmail").value(true))
                .andReturn();

        Map<String, Object> receipt = objectMapper.readValue(
                submitResult.getResponse().getContentAsString(),
                new TypeReference<>() {}
        );
        String caseRef = String.valueOf(receipt.get("caseReference"));
        String trackingSecret = String.valueOf(receipt.get("trackingSecret"));

        // Verify the submission confirmation is recorded without a direct access token or report content.
        List<EmailNotificationLog> initialLogs = awaitLogsWithStatus(caseRef, "SUBMITTED");
        assertFalse(initialLogs.isEmpty(), "Initial confirmation email should be logged.");
        assertEquals("selam.reporter@bdu.edu.et", initialLogs.get(0).getRecipientEmail());
        assertEquals("SUBMITTED", initialLogs.get(0).getReportStatus());
        assertFalse(initialLogs.get(0).getBodyPreview().contains("token="));
        assertFalse(initialLogs.get(0).getBodyPreview().contains("Harassment concern"));

        SafeguardingCase savedCase = caseRepository.findByCaseReferenceIgnoreCase(caseRef).orElseThrow();
        assertNotNull(savedCase.getPublicAccessToken());

        // Direct token access must not bypass email verification.
        String tokenTrackBody = """
                {
                  "caseReference": "%s",
                  "accessToken": "%s"
                }
                """.formatted(caseRef, savedCase.getPublicAccessToken());

        mockMvc.perform(post("/api/cases/track")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tokenTrackBody))
                .andExpect(status().isBadRequest());

        // Request a reference-bound email verification code.
        mockMvc.perform(post("/api/cases/track/email/request-code")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "caseReference": "%s", "email": "selam.reporter@bdu.edu.et" }
                                """.formatted(caseRef)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("If the reference and email match a report, a verification code will be sent."))
                .andExpect(jsonPath("$.caseCount").doesNotExist())
                .andExpect(jsonPath("$.sent").doesNotExist());

        // Confirm code material is not stored in notification logs; set a known hashed value for this integration test.
        List<EmailNotificationLog> verifyLogs = awaitLogsWithStatus(caseRef, "VERIFICATION_CODE");
        assertFalse(verifyLogs.isEmpty(), "Verification code email should be logged.");
        assertFalse(verifyLogs.stream().anyMatch(log -> log.getReportStatus().equals("VERIFICATION_CODE")
                && log.getBodyPreview().matches("(?s).*\\d{6}.*")));
        EmailVerificationCode challenge = verificationCodeRepository
                .findTopByCaseReferenceIgnoreCaseOrderByCreatedAtDesc(caseRef).orElseThrow();
        assertEquals(10, java.time.Duration.between(java.time.OffsetDateTime.now(), challenge.getExpiresAt()).toMinutes(), 1);
        challenge.setCodeHash(passwordEncoder.encode("123456"));
        verificationCodeRepository.save(challenge);

        mockMvc.perform(post("/api/cases/track/email/verify")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"caseReference\":\"%s\",\"email\":\"selam.reporter@bdu.edu.et\",\"code\":\"000000\"}"
                                .formatted(caseRef)))
                .andExpect(status().isBadRequest());
        assertEquals(1, verificationCodeRepository
                .findTopByCaseReferenceIgnoreCaseOrderByCreatedAtDesc(caseRef).orElseThrow().getAttempts());

        MvcResult verifyResult = mockMvc.perform(post("/api/cases/track/email/verify")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "caseReference": "%s",
                                  "email": "selam.reporter@bdu.edu.et",
                                  "code": "123456"
                                }
                                """.formatted(caseRef)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.emailSessionToken").isNotEmpty())
                .andExpect(jsonPath("$.report.caseReference").value(caseRef))
                .andExpect(jsonPath("$.report.title").doesNotExist())
                .andReturn();

        Map<String, Object> verifyJson = objectMapper.readValue(
                verifyResult.getResponse().getContentAsString(),
                new TypeReference<>() {}
        );
        String emailSessionToken = String.valueOf(verifyJson.get("emailSessionToken"));
        assertTrue(verificationCodeRepository.findBySessionToken(emailSessionToken).isEmpty(),
                "The raw access session token must not be stored in the database.");

        mockMvc.perform(post("/api/cases/track")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "caseReference": "%s",
                                  "emailSessionToken": "%s"
                                }
                                """.formatted(caseRef, emailSessionToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.caseReference").value(caseRef))
                .andExpect(jsonPath("$.progress[0].title").value("SUBMITTED"))
                .andExpect(jsonPath("$.progress[0].changedAt").isNotEmpty())
                .andExpect(jsonPath("$.progress[0].active").value(true))
                .andExpect(jsonPath("$.title").doesNotExist())
                .andExpect(jsonPath("$.statusHistory[0].changeReason").doesNotExist());

        mockMvc.perform(post("/api/cases/track")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"caseReference\":\"OTHER-REF\",\"emailSessionToken\":\"%s\"}".formatted(emailSessionToken)))
                .andExpect(status().isNotFound());

        // 3c. Track case publicly with reference + secret
        String trackBody = """
                {
                  "caseReference": "%s",
                  "trackingSecret": "%s"
                }
                """.formatted(caseRef, trackingSecret);

        mockMvc.perform(post("/api/cases/track")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(trackBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.caseReference").value(caseRef))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.title").doesNotExist());

        // 4. Resend status email
        mockMvc.perform(post("/api/cases/track/resend-email")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(trackBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.caseReference").value(caseRef));

        // 5. Admin login, view cases, assign officer, and update status
        String adminLoginBody = """
                {
                  "usernameOrEmail": "admin",
                  "password": "BduAdmin@2026!"
                }
                """;
        MvcResult adminLogin = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(adminLoginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andReturn();

        MockHttpSession adminSession = (MockHttpSession) adminLogin.getRequest().getSession(false);
        assertNotNull(adminSession);

        mockMvc.perform(get("/api/auth/me").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.username").value("admin"));

        mockMvc.perform(patch("/api/admin/reports/" + receipt.get("id") + "/status")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newStatus\":\"UNDER_REVIEW\",\"changeReason\":\"Internal review note must not be public.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNDER_REVIEW"));
        awaitLogsWithStatus(caseRef, "UNDER_REVIEW");

        User officer = userRepository.findByUsername("officer").orElseThrow();
        String assignBody = """
                {
                  "assignedUserId": "%s",
                  "assignmentReason": "Assigning to BDU Safeguarding Officer"
                }
                """.formatted(officer.getId());

        mockMvc.perform(post("/api/cases/" + caseRef + "/assignments")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.assignedUsername").value("officer"));

        // 6. Officer login, view assigned cases, update status, and record decision
        String officerLoginBody = """
                {
                  "usernameOrEmail": "officer@bdu.edu.et",
                  "password": "BduOfficer@2026!"
                }
                """;
        MvcResult officerLogin = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(officerLoginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andReturn();

        MockHttpSession officerSession = (MockHttpSession) officerLogin.getRequest().getSession(false);
        assertNotNull(officerSession);

        mockMvc.perform(get("/api/cases/my-assigned").session(officerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].caseReference").isNotEmpty());

        String statusBody = """
                {
                  "newStatus": "INVESTIGATION",
                  "changeReason": "Officer started formal investigation"
                }
                """;
        mockMvc.perform(patch("/api/cases/" + caseRef + "/status")
                        .session(officerSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.newStatus").value("INVESTIGATION"));

        // Send a non-confidential officer message and verify email notification is logged
        mockMvc.perform(post("/api/cases/" + caseRef + "/communications")
                        .session(officerSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "message": "Please share any additional witnesses if available.",
                                  "confidential": false
                                }
                                """))
                .andExpect(status().isCreated());

        String decisionBody = """
                {
                  "decisionType": "RESOLVED",
                  "decisionReference": "BDU-DEC-%d",
                  "rationale": "Investigation completed and corrective safeguarding actions taken."
                }
                """.formatted(System.currentTimeMillis());
        mockMvc.perform(post("/api/cases/" + caseRef + "/decisions")
                        .session(officerSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(decisionBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.decisionType").value("RESOLVED"));

        // Verify email status notifications were recorded for SUBMITTED, UNDER_REVIEW, INVESTIGATION, OFFICER_MESSAGE, and RESOLVED
        List<EmailNotificationLog> allCaseEmails = awaitLogsWithStatus(caseRef, "RESOLVED");
        List<String> statusesSent = allCaseEmails.stream()
                .map(EmailNotificationLog::getReportStatus)
                .toList();
        assertTrue(statusesSent.contains("SUBMITTED"));
        assertTrue(statusesSent.contains("UNDER_REVIEW"));
        assertTrue(statusesSent.contains("INVESTIGATION"));
        assertTrue(statusesSent.contains("OFFICER_MESSAGE"));
        assertTrue(statusesSent.contains("RESOLVED"));
    }

    private List<EmailNotificationLog> awaitLogsWithStatus(String caseReference, String expectedStatus)
            throws InterruptedException {
        long deadline = System.nanoTime() + java.time.Duration.ofSeconds(5).toNanos();
        List<EmailNotificationLog> logs;
        do {
            logs = emailLogRepository.findByCaseReferenceIgnoreCaseOrderBySentAtDesc(caseReference);
            if (logs.stream().anyMatch(log -> expectedStatus.equals(log.getReportStatus()))) return logs;
            Thread.sleep(50);
        } while (System.nanoTime() < deadline);
        return logs;
    }
}
