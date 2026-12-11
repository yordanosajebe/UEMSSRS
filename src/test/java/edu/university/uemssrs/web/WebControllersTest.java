package edu.university.uemssrs.web;

import edu.university.uemssrs.config.SecurityConfig;
import edu.university.uemssrs.controller.web.AuthPageController;
import edu.university.uemssrs.controller.web.DashboardPageController;
import edu.university.uemssrs.controller.web.NotificationPageController;
import edu.university.uemssrs.controller.web.PortalModelAdvice;
import edu.university.uemssrs.controller.web.ProfilePageController;
import edu.university.uemssrs.controller.web.PublicPageController;
import edu.university.uemssrs.controller.web.ReportPageController;
import edu.university.uemssrs.dto.mapper.UserMapper;
import edu.university.uemssrs.dto.response.CategoryResponse;
import edu.university.uemssrs.dto.response.NotificationResponse;
import edu.university.uemssrs.dto.response.ReportResponse;
import edu.university.uemssrs.entity.NotificationType;
import edu.university.uemssrs.entity.ReportStatus;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.security.CurrentUserService;
import edu.university.uemssrs.service.CaseCategoryService;
import edu.university.uemssrs.service.NotificationService;
import edu.university.uemssrs.service.ReportService;
import edu.university.uemssrs.service.UserService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {
        PublicPageController.class,
        AuthPageController.class,
        DashboardPageController.class,
        ReportPageController.class,
        NotificationPageController.class,
        ProfilePageController.class
})
@Import({SecurityConfig.class, PortalModelAdvice.class, UserMapper.class})
class WebControllersTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CurrentUserService currentUserService;
    @MockitoBean
    private ReportService reportService;
    @MockitoBean
    private CaseCategoryService caseCategoryService;
    @MockitoBean
    private NotificationService notificationService;
    @MockitoBean
    private UserService userService;

    private UUID userId;
    private User testUser;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        testUser = new User("jdoe", "Jane", "Doe", "jdoe@university.edu", "hashed");
        ReflectionTestUtils.setField(testUser, "id", userId);

        when(currentUserService.getRequiredUser(any())).thenReturn(testUser);
        when(currentUserService.getRoleLabels(any())).thenReturn(List.of("REPORTER"));
        when(notificationService.countUnreadNotifications(userId)).thenReturn(1L);
    }

    @Test
    void publicPagesRenderSuccessfully() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isOk()).andExpect(view().name("public/home"));
        mockMvc.perform(get("/about")).andExpect(status().isOk()).andExpect(view().name("public/about"));
        mockMvc.perform(get("/login")).andExpect(status().isOk()).andExpect(view().name("auth/login"));
        mockMvc.perform(get("/register")).andExpect(status().isOk()).andExpect(view().name("auth/register"));
    }

    @Test
    void unauthenticatedPortalRoutesRedirectToLogin() throws Exception {
        mockMvc.perform(get("/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        mockMvc.perform(get("/reports"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    @WithMockUser(username = "jdoe", roles = "REPORTER")
    void authenticatedPortalPagesRenderWithValidTemplates() throws Exception {
        ReportResponse report = new ReportResponse();
        report.setId(UUID.randomUUID());
        report.setTitle("Safety hazard");
        report.setDescription("Stairwell light out");
        report.setCategoryName("Health and Safety");
        report.setStatus(ReportStatus.SUBMITTED);
        report.setSubmittedAt(OffsetDateTime.now());

        when(reportService.countReportsByReporter(userId)).thenReturn(1L);
        when(reportService.countPendingReportsByReporter(userId)).thenReturn(1L);
        when(reportService.countInProgressReportsByReporter(userId)).thenReturn(0L);
        when(reportService.countResolvedReportsByReporter(userId)).thenReturn(0L);
        when(reportService.getRecentReportResponsesByReporter(eq(userId), anyInt()))
                .thenReturn(List.of(report));
        when(reportService.getReportResponsesByReporter(eq(userId), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(report)));

        CategoryResponse category = new CategoryResponse();
        category.setId(UUID.randomUUID());
        category.setName("Health and Safety");
        category.setActive(true);
        when(caseCategoryService.getActiveCategoryResponses()).thenReturn(List.of(category));

        NotificationResponse notification = new NotificationResponse();
        notification.setId(UUID.randomUUID());
        notification.setTitle("Report Received");
        notification.setMessage("Your report was received.");
        notification.setType(NotificationType.GENERAL);
        notification.setRead(false);
        notification.setCreatedAt(OffsetDateTime.now());
        when(notificationService.getActiveNotificationResponses(eq(userId), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(notification)));

        mockMvc.perform(get("/dashboard"))
                .andExpect(status().isOk())
                .andExpect(view().name("portal/dashboard"));

        mockMvc.perform(get("/reports"))
                .andExpect(status().isOk())
                .andExpect(view().name("portal/reports"));

        mockMvc.perform(get("/reports/create"))
                .andExpect(status().isOk())
                .andExpect(view().name("portal/create-report"));

        mockMvc.perform(get("/notifications"))
                .andExpect(status().isOk())
                .andExpect(view().name("portal/notifications"));

        mockMvc.perform(get("/profile"))
                .andExpect(status().isOk())
                .andExpect(view().name("portal/profile"));
    }

    @Test
    @WithMockUser(username = "jdoe", roles = "REPORTER")
    void submitCreateReportRedirectsOnSuccess() throws Exception {
        UUID categoryId = UUID.randomUUID();
        when(reportService.submitReport(any(), eq(userId))).thenReturn(new ReportResponse());

        mockMvc.perform(post("/reports/create")
                        .with(csrf())
                        .param("title", "Lighting issue")
                        .param("categoryId", categoryId.toString())
                        .param("description", "Hallway lighting needs repair.")
                        .param("anonymous", "false"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reports"));
    }
}
