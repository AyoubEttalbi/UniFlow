package com.uniflow.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.uniflow.backend.activity.domain.Activity;
import com.uniflow.backend.activity.infrastructure.ActivityRepository;
import com.uniflow.backend.group.domain.ProjectGroup;
import com.uniflow.backend.group.infrastructure.ProjectGroupRepository;
import com.uniflow.backend.group.infrastructure.TaskRepository;
import com.uniflow.backend.group.infrastructure.TaskSubmissionRepository;
import com.uniflow.backend.identity.infrastructure.UserRepository;
import com.uniflow.backend.notification.infrastructure.NotificationRepository;
import com.uniflow.shared.dto.GroupIntelligenceResponse;
import com.uniflow.shared.dto.GroupResponse;
import com.uniflow.shared.dto.HeatmapResponse;
import com.uniflow.shared.dto.LoginRequest;
import com.uniflow.shared.dto.NotificationResponse;
import com.uniflow.shared.dto.PageResponse;
import com.uniflow.shared.dto.PlannerDashboardResponse;
import com.uniflow.shared.dto.ReviewRequest;
import com.uniflow.shared.dto.SubmissionResponse;
import com.uniflow.shared.dto.TokenResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@TestPropertySource(properties = {
        "app.demo.enabled=true",
        "app.demo.password=SeededPass123!"
})
class DemoPathIntegrationTest {

    private static final String DEMO_PASSWORD = "SeededPass123!";

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    MockMvc mockMvc;
    @Autowired
    ObjectMapper objectMapper;
    @Autowired
    ActivityRepository activityRepository;
    @Autowired
    ProjectGroupRepository groupRepository;
    @Autowired
    TaskRepository taskRepository;
    @Autowired
    NotificationRepository notificationRepository;
    @Autowired
    TaskSubmissionRepository submissionRepository;
    @Autowired
    UserRepository userRepository;

    @Test
    void demoSeedSupportsSmokeWorkflow() throws Exception {
        String adminToken = login("admin@uniflow.edu", "Admin1234!");
        String teacherToken = login("demo.teacher@uniflow.edu", DEMO_PASSWORD);
        String studentToken = login("demo.student01@uniflow.edu", DEMO_PASSWORD);
        String student04Token = login("demo.student04@uniflow.edu", DEMO_PASSWORD);

        MvcResult dashboardResult = mockMvc.perform(get("/api/v1/planner/dashboard")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andReturn();
        PlannerDashboardResponse dashboard = objectMapper.readValue(
                dashboardResult.getResponse().getContentAsString(), PlannerDashboardResponse.class);
        assertThat(dashboard.totalRemainingHours()).isEqualByComparingTo("21.00");

        Activity project = activityRepository.findAll().stream()
                .filter(activity -> activity.getTitle().startsWith("Demo Project"))
                .findFirst().orElseThrow();

        MvcResult groupsResult = mockMvc.perform(get("/api/v1/projects/{projectId}/groups", project.getId())
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk())
                .andReturn();
        List<GroupResponse> groups = objectMapper.readValue(groupsResult.getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, GroupResponse.class));
        assertThat(groups).hasSize(8);

        MvcResult heatmapResult = mockMvc.perform(get("/api/v1/projects/{projectId}/heatmap", project.getId())
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk())
                .andReturn();
        HeatmapResponse heatmap = objectMapper.readValue(
                heatmapResult.getResponse().getContentAsString(), HeatmapResponse.class);
        assertThat(heatmap.groups()).hasSize(8);
        assertThat(heatmap.milestones()).hasSize(4);

        ProjectGroup redGroup = groupRepository.findAll().stream()
                .filter(group -> "Demo Group C".equals(group.getName()))
                .findFirst().orElseThrow();
        MvcResult intelligenceResult = mockMvc.perform(get("/api/v1/groups/{groupId}/intelligence", redGroup.getId())
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk())
                .andReturn();
        GroupIntelligenceResponse intelligence = objectMapper.readValue(
                intelligenceResult.getResponse().getContentAsString(), GroupIntelligenceResponse.class);
        assertThat(intelligence.health().severity()).isIn("ALERT", "WATCH");
        assertThat(intelligence.risk().status()).isIn("BEHIND", "AT_RISK");

        ProjectGroup deliveryGroup = groupRepository.findAll().stream()
                .filter(group -> "Demo Group D".equals(group.getName()))
                .findFirst().orElseThrow();
        var implementation = taskRepository.findAllByGroupIdOrderByCreatedAtAsc(deliveryGroup.getId()).stream()
                .filter(task -> "Implementation".equals(task.getTitle()))
                .findFirst().orElseThrow();

        MockMultipartFile file = new MockMultipartFile("file", "demo-work.txt", "text/plain",
                "UniFlow demo work".getBytes(StandardCharsets.UTF_8));
        long notificationsBeforeReview = notificationRepository.findAll().stream()
                .filter(notification -> notification.getUserId().equals(userRepository
                        .findByEmailIgnoreCase("demo.student04@uniflow.edu").orElseThrow().getId()))
                .count();
        MvcResult submitResult = mockMvc.perform(multipart("/api/v1/tasks/{taskId}/submissions", implementation.getId())
                        .file(file)
                        .param("notes", "Demo path submission")
                        .header("Authorization", bearer(student04Token)))
                .andExpect(status().isOk())
                .andReturn();
        SubmissionResponse submission = objectMapper.readValue(
                submitResult.getResponse().getContentAsString(), SubmissionResponse.class);
        assertThat(submission.status()).isEqualTo("SUBMITTED");

        MvcResult reviewResult = mockMvc.perform(post("/api/v1/submissions/{submissionId}/review", submission.id())
                        .header("Authorization", bearer(teacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ReviewRequest(
                                "UNDER_REVIEW", "Looks good, waiting for final checks.",
                                BigDecimal.valueOf(16), BigDecimal.valueOf(20)))))
                .andExpect(status().isOk())
                .andReturn();
        SubmissionResponse reviewed = objectMapper.readValue(
                reviewResult.getResponse().getContentAsString(), SubmissionResponse.class);
        assertThat(reviewed.status()).isEqualTo("UNDER_REVIEW");

        MvcResult notificationsResult = mockMvc.perform(get("/api/v1/notifications")
                        .header("Authorization", bearer(student04Token)))
                .andExpect(status().isOk())
                .andReturn();
        PageResponse<NotificationResponse> notifications = objectMapper.readValue(
                notificationsResult.getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructParametricType(PageResponse.class, NotificationResponse.class));
        assertThat(notifications.content()).anySatisfy(notification ->
                assertThat(notification.type()).isEqualTo("SUBMISSION_FEEDBACK"));
        assertThat(notificationRepository.findAll().stream()
                .filter(notification -> notification.getUserId().equals(userRepository
                        .findByEmailIgnoreCase("demo.student04@uniflow.edu").orElseThrow().getId()))
                .count()).isEqualTo(notificationsBeforeReview + 1);

        assertThat(submissionRepository.findAll()).isNotEmpty();
        assertThat(adminToken).isNotBlank();
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readValue(result.getResponse().getContentAsString(), TokenResponse.class).accessToken();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
