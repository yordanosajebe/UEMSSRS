package edu.university.uemssrs.api;

import edu.university.uemssrs.entity.AuditEvent;
import edu.university.uemssrs.entity.Notification;
import edu.university.uemssrs.entity.NotificationType;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.repository.AuditEventRepository;
import edu.university.uemssrs.repository.NotificationRepository;
import edu.university.uemssrs.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class AdminDeleteAccountTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private AuditEventRepository auditEventRepository;

    @Test
    void adminCanDeleteOfficerAndUserWithDependentRecords() throws Exception {
        MockHttpSession adminSession = loginAsAdmin();

        // 1. Create and delete an officer
        String uniqueSuffix = UUID.randomUUID().toString().substring(0, 8);
        String officerPayload = """
                {
                  "username": "temp.off.%s",
                  "firstName": "Temp",
                  "lastName": "Officer",
                  "email": "temp.off.%s@bdu.edu.et",
                  "password": "TempOfficerPass123!",
                  "role": "SAFEGUARDING_OFFICER"
                }
                """.formatted(uniqueSuffix, uniqueSuffix);

        MvcResult createOfficerRes = mockMvc.perform(post("/api/admin/officers")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(officerPayload))
                .andExpect(status().isCreated())
                .andReturn();

        Map<String, Object> officerDto = objectMapper.readValue(
                createOfficerRes.getResponse().getContentAsString(),
                new TypeReference<>() {}
        );
        UUID officerId = UUID.fromString(String.valueOf(officerDto.get("id")));
        User savedOfficer = userRepository.findById(officerId).orElseThrow();

        // Attach dependent notification + audit event to verify FK cleanup
        Notification officerNotif = new Notification();
        officerNotif.setRecipient(savedOfficer);
        officerNotif.setTitle("Test");
        officerNotif.setMessage("Dependent notification");
        officerNotif.setType(NotificationType.GENERAL);
        notificationRepository.save(officerNotif);

        AuditEvent officerAudit = new AuditEvent();
        officerAudit.setUser(savedOfficer);
        officerAudit.setAction("TEST_ACTION");
        auditEventRepository.save(officerAudit);

        mockMvc.perform(delete("/api/admin/officers/" + officerId)
                        .session(adminSession)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Officer account deleted successfully."));

        assertFalse(userRepository.existsById(officerId));

        // 2. Create and delete a regular user
        String userPayload = """
                {
                  "username": "temp.usr.%s",
                  "firstName": "Temp",
                  "lastName": "User",
                  "email": "temp.usr.%s@bdu.edu.et",
                  "password": "TempUserPass123!"
                }
                """.formatted(uniqueSuffix, uniqueSuffix);

        MvcResult createUserRes = mockMvc.perform(post("/api/admin/users")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userPayload))
                .andExpect(status().isCreated())
                .andReturn();

        Map<String, Object> userDto = objectMapper.readValue(
                createUserRes.getResponse().getContentAsString(),
                new TypeReference<>() {}
        );
        UUID userId = UUID.fromString(String.valueOf(userDto.get("id")));

        mockMvc.perform(delete("/api/admin/users/" + userId)
                        .session(adminSession)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("User account deleted successfully."));

        assertFalse(userRepository.existsById(userId));

        // 3. System admin account remains protected with a clear 400 error
        User adminUser = userRepository.findByUsername("admin").orElseThrow();
        mockMvc.perform(delete("/api/admin/users/" + adminUser.getId())
                        .session(adminSession)
                        .with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("This system account cannot be deleted."));
    }

    private MockHttpSession loginAsAdmin() throws Exception {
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
                .andReturn();
        MockHttpSession session = (MockHttpSession) adminLogin.getRequest().getSession(false);
        assertNotNull(session);
        return session;
    }
}
