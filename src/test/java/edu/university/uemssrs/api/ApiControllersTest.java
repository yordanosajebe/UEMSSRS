package edu.university.uemssrs.api;

import edu.university.uemssrs.config.SecurityConfig;
import edu.university.uemssrs.controller.api.AuthApiController;
import edu.university.uemssrs.controller.api.CategoryApiController;
import edu.university.uemssrs.controller.api.NotificationApiController;
import edu.university.uemssrs.controller.api.ReportApiController;
import edu.university.uemssrs.controller.api.UserApiController;
import edu.university.uemssrs.dto.mapper.UserMapper;
import edu.university.uemssrs.dto.response.CategoryResponse;
import edu.university.uemssrs.dto.response.ReportResponse;
import edu.university.uemssrs.entity.ReportStatus;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.exception.ApiExceptionHandler;
import edu.university.uemssrs.repository.UserRepository;
import edu.university.uemssrs.security.CurrentUserService;
import edu.university.uemssrs.service.CaseCategoryService;
import edu.university.uemssrs.service.NotificationService;
import edu.university.uemssrs.service.RegistrationService;
import edu.university.uemssrs.service.ReportService;
import edu.university.uemssrs.service.UserService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {
        AuthApiController.class,
        UserApiController.class,
        CategoryApiController.class,
        ReportApiController.class,
        NotificationApiController.class
})
@Import({SecurityConfig.class, ApiExceptionHandler.class, UserMapper.class})
class ApiControllersTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthenticationManager authenticationManager;
    @MockitoBean
    private RegistrationService registrationService;
    @MockitoBean
    private UserRepository userRepository;
    @MockitoBean
    private CurrentUserService currentUserService;
    @MockitoBean
    private UserService userService;
    @MockitoBean
    private CaseCategoryService caseCategoryService;
    @MockitoBean
    private ReportService reportService;
    @MockitoBean
    private NotificationService notificationService;

    @Test
    void unauthenticatedApiRequestReturns401() throws Exception {
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "alice", roles = "REPORTER")
    void authenticatedSessionReturnsUserAndAuthorities() throws Exception {
        User saved = new User("alice", "Alice", "Smith", "alice@university.edu", "hash");
        ReflectionTestUtils.setField(saved, "id", UUID.randomUUID());
        when(userRepository.findByUsernameAndEnabledTrue("alice"))
                .thenReturn(java.util.Optional.of(saved));

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.user.username").value("alice"))
                .andExpect(jsonPath("$.authorities[0]").value("ROLE_REPORTER"));
    }

    @Test
    void csrfAndRegisterWorkProperly() throws Exception {
        mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.headerName").value("X-CSRF-TOKEN"))
                .andExpect(jsonPath("$.token").isNotEmpty());

        User saved = new User("alice", "Alice", "Smith", "alice@university.edu", "hash");
        ReflectionTestUtils.setField(saved, "id", UUID.randomUUID());
        when(registrationService.register(any())).thenReturn(saved);

        String body = """
                {
                  "username": "alice",
                  "firstName": "Alice",
                  "lastName": "Smith",
                  "email": "alice@university.edu",
                  "password": "StrongPassword123!"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("alice"));
    }

    @Test
    void invalidRegistrationPayloadReturnsStructuredFieldErrors() throws Exception {
        String invalidBody = """
                {
                  "username": "ab",
                  "firstName": "",
                  "lastName": "Smith",
                  "email": "not-an-email",
                  "password": "short"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.username").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    @WithMockUser(username = "alice", roles = "REPORTER")
    void authenticatedCategoriesAndReportSubmitWork() throws Exception {
        CategoryResponse category = new CategoryResponse();
        UUID categoryId = UUID.randomUUID();
        category.setId(categoryId);
        category.setName("Academic Integrity");
        category.setActive(true);
        when(caseCategoryService.getActiveCategoryResponses()).thenReturn(List.of(category));

        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Academic Integrity"));

        User user = new User("alice", "Alice", "Smith", "alice@university.edu", "hash");
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        when(currentUserService.getRequiredUser(any())).thenReturn(user);

        ReportResponse created = new ReportResponse();
        created.setId(UUID.randomUUID());
        created.setTitle("Lab issue");
        created.setStatus(ReportStatus.SUBMITTED);
        when(reportService.submitReport(any(), any())).thenReturn(created);

        String reportPayload = """
                {
                  "title": "Lab issue",
                  "description": "Unsafe storage of reagents.",
                  "anonymous": false,
                  "categoryId": "%s"
                }
                """.formatted(categoryId);

        mockMvc.perform(post("/api/reports")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reportPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Lab issue"));
    }
}
