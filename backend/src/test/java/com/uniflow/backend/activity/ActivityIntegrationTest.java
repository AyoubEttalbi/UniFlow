package com.uniflow.backend.activity;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.uniflow.backend.academic.domain.School;
import com.uniflow.backend.academic.infrastructure.SchoolRepository;
import com.uniflow.backend.identity.domain.User;
import com.uniflow.backend.identity.infrastructure.RoleRepository;
import com.uniflow.backend.identity.infrastructure.UserRepository;
import com.uniflow.shared.dto.ActivityRequest;
import com.uniflow.shared.dto.ActivityResponse;
import com.uniflow.shared.dto.AttachmentResponse;
import com.uniflow.shared.dto.CreateAcademicYearRequest;
import com.uniflow.shared.dto.CreateModuleRequest;
import com.uniflow.shared.dto.CreateSemesterRequest;
import com.uniflow.shared.dto.EnrollStudentRequest;
import com.uniflow.shared.dto.LoginRequest;
import com.uniflow.shared.dto.PlannerDashboardResponse;
import com.uniflow.shared.dto.TokenResponse;
import com.uniflow.shared.dto.UpdateCompletionRequest;
import com.uniflow.shared.dto.WorkloadItem;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@TestPropertySource(properties = {
        "app.storage.location=target/test-uploads",
        "spring.jpa.properties.hibernate.generate_statistics=true"
})
class ActivityIntegrationTest {

    private static final String TEST_PASSWORD = "Test1234!";

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    UserRepository userRepository;

    @Autowired
    RoleRepository roleRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    EntityManagerFactory entityManagerFactory;

    @Autowired
    SchoolRepository schoolRepository;

    private UUID schoolId;
    private User teacher;
    private User otherTeacher;
    private String adminToken;
    private String teacherToken;
    private String otherTeacherToken;

    @BeforeEach
    void setUp() throws Exception {
        adminToken = login("admin@uniflow.edu", "Admin1234!");
        User admin = userRepository.findByEmailIgnoreCase("admin@uniflow.edu").orElseThrow();
        schoolId = admin.getSchoolId();

        teacher = ensureUser("prof.smith@uniflow.edu", "TEACHER", "Alan", "Smith");
        otherTeacher = ensureUser("prof.jones@uniflow.edu", "TEACHER", "Bob", "Jones");
        teacherToken = login(teacher.getEmail(), TEST_PASSWORD);
        otherTeacherToken = login(otherTeacher.getEmail(), TEST_PASSWORD);
    }

    @Test
    void teacherLifecycleAndStudentVisibility() throws Exception {
        User student = createStudent("visibility");
        String studentToken = login(student.getEmail(), TEST_PASSWORD);
        UUID moduleId = createStructure(student, "visibility");

        ActivityResponse draft = createActivity(
                moduleId,
                "TD",
                "Network TD",
                Instant.now().plus(2, ChronoUnit.DAYS),
                "2",
                "10",
                null
        );
        assertThat(draft.status()).isEqualTo("DRAFT");

        mockMvc.perform(get("/api/v1/activities/{activityId}", draft.id())
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        mockMvc.perform(post("/api/v1/modules/{moduleId}/activities", moduleId)
                        .header("Authorization", bearer(studentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(activityRequest(
                                "TD", "Student attempt", Instant.now().plus(1, ChronoUnit.DAYS), "1", "10", null))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/activities/{activityId}/publish", draft.id())
                        .header("Authorization", bearer(otherTeacherToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        ActivityResponse published = publish(draft.id());
        assertThat(published.status()).isEqualTo("PUBLISHED");

        mockMvc.perform(get("/api/v1/activities/{activityId}", draft.id())
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Network TD"))
                .andExpect(jsonPath("$.status").value("PUBLISHED"));

        mockMvc.perform(get("/api/v1/activities")
                        .param("moduleId", moduleId.toString())
                        .param("type", "TD")
                        .param("q", "network")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(draft.id().toString()));

        mockMvc.perform(get("/api/v1/activities")
                        .header("Authorization", bearer(otherTeacherToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(get("/api/v1/activities/{activityId}", draft.id())
                        .header("Authorization", bearer(otherTeacherToken)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/activities")
                        .param("status", "DRAFT")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isForbidden());
    }

    @Test
    void dashboardMatchesTwentyOneHourExample() throws Exception {
        User student = createStudent("dashboard");
        String studentToken = login(student.getEmail(), TEST_PASSWORD);
        UUID moduleId = createStructure(student, "dashboard");
        Instant now = Instant.now();

        createPublishedActivity(moduleId, "TD", "Network TD", now.plus(1, ChronoUnit.DAYS), "2", "10", null);
        createPublishedActivity(moduleId, "TP", "AI TP", now.plus(2, ChronoUnit.DAYS), "3", "20", null);
        createPublishedActivity(moduleId, "PROJECT", "Java project", now.plus(5, ChronoUnit.DAYS), "12", "40", null);
        createPublishedActivity(moduleId, "COURSE", "Database revision", now.plus(4, ChronoUnit.DAYS), "4", "10", null);

        MvcResult result = mockMvc.perform(get("/api/v1/planner/dashboard")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andReturn();

        PlannerDashboardResponse dashboard = objectMapper.readValue(
                result.getResponse().getContentAsString(), PlannerDashboardResponse.class);

        assertThat(dashboard.totalRemainingHours()).isEqualByComparingTo("21.00");
        assertThat(dashboard.recommendedDailyHours()).isEqualByComparingTo("4.2");
        assertThat(dashboard.highWorkload()).isTrue();
        assertThat(dashboard.farthestDeadlineDays()).isEqualTo(5);
        assertThat(dashboard.todayPlan()).extracting(WorkloadItem::title)
                .containsExactly("Network TD", "AI TP");
        assertThat(dashboard.todayPlan().get(0).suggestedHoursToday()).isEqualByComparingTo("2.00");
        assertThat(dashboard.todayPlan().get(1).suggestedHoursToday()).isEqualByComparingTo("2.20");
        assertThat(dashboard.upcoming()).extracting(WorkloadItem::title)
                .contains("Network TD", "AI TP", "Java project", "Database revision");
        assertThat(dashboard.overdue()).isEmpty();
        assertThat(dashboard.modules()).extracting(module -> module.id()).containsExactly(moduleId);
    }

    @Test
    void searchFiltersAndPaginates() throws Exception {
        User student = createStudent("search");
        String studentToken = login(student.getEmail(), TEST_PASSWORD);
        UUID moduleId = createStructure(student, "search");
        Instant now = Instant.now();

        createPublishedActivity(moduleId, "TD", "Network TD", now.plus(1, ChronoUnit.DAYS), "2", "10", null);
        createPublishedActivity(moduleId, "TP", "AI TP", now.plus(3, ChronoUnit.DAYS), "3", "20", null);
        createPublishedActivity(moduleId, "PROJECT", "Java Project", now.plus(5, ChronoUnit.DAYS), "12", "40", null);

        mockMvc.perform(get("/api/v1/activities")
                        .param("moduleId", moduleId.toString())
                        .param("type", "TD")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Network TD"));

        mockMvc.perform(get("/api/v1/activities")
                        .param("q", "network")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(get("/api/v1/activities")
                        .param("moduleId", moduleId.toString())
                        .param("type", "TD")
                        .param("q", "network")
                        .param("from", now.toString())
                        .param("to", now.plus(2, ChronoUnit.DAYS).toString())
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Network TD"));

        mockMvc.perform(get("/api/v1/activities")
                        .param("from", now.plus(2, ChronoUnit.DAYS).toString())
                        .param("to", now.plus(4, ChronoUnit.DAYS).toString())
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("AI TP"));

        mockMvc.perform(get("/api/v1/activities")
                        .param("page", "0")
                        .param("size", "2")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content.length()").value(2));

        mockMvc.perform(get("/api/v1/activities")
                        .param("page", "1")
                        .param("size", "2")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1));

        mockMvc.perform(get("/api/v1/activities")
                        .param("type", "HOMEWORK")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_ACTIVITY_TYPE"));

        User otherStudent = createStudent("other");
        UUID otherModuleId = createStructure(otherStudent, "other");
        mockMvc.perform(get("/api/v1/activities")
                        .param("moduleId", otherModuleId.toString())
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isForbidden());
    }

    @Test
    void completionUpdatesWorkloadAndProjectsAreRejected() throws Exception {
        User student = createStudent("completion");
        String studentToken = login(student.getEmail(), TEST_PASSWORD);
        UUID moduleId = createStructure(student, "completion");
        Instant now = Instant.now();

        ActivityResponse td = createPublishedActivity(
                moduleId,
                "TD",
                "Network TD",
                now.plus(2, ChronoUnit.DAYS),
                "2",
                "10",
                null
        );

        mockMvc.perform(put("/api/v1/activities/{activityId}/completion", td.id())
                        .header("Authorization", bearer(studentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateCompletionRequest("IN_PROGRESS", new BigDecimal("0.5")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completionStatus").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.remainingHours").value(0.5));

        mockMvc.perform(get("/api/v1/planner/dashboard")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRemainingHours").value(0.5));

        mockMvc.perform(put("/api/v1/activities/{activityId}/completion", td.id())
                        .header("Authorization", bearer(studentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateCompletionRequest("COMPLETED", null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completionStatus").value("COMPLETED"))
                .andExpect(jsonPath("$.remainingHours").value(0.0));

        mockMvc.perform(get("/api/v1/planner/dashboard")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRemainingHours").value(0.0));

        ActivityResponse project = createPublishedActivity(
                moduleId,
                "PROJECT",
                "Java project",
                now.plus(5, ChronoUnit.DAYS),
                "12",
                "40",
                null
        );

        mockMvc.perform(put("/api/v1/activities/{activityId}/completion", project.id())
                        .header("Authorization", bearer(studentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateCompletionRequest("IN_PROGRESS", new BigDecimal("1.0")))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMPLETION_NOT_ALLOWED"));
    }

    @Test
    void calendarExportsIcsWithUtcDeadlines() throws Exception {
        User student = createStudent("ics");
        String studentToken = login(student.getEmail(), TEST_PASSWORD);
        UUID moduleId = createStructure(student, "ics");
        Instant due = Instant.parse("2026-12-15T10:00:00Z");

        createPublishedActivity(moduleId, "TD", "Network TD; finish, review", due, "2", "10", null);

        MvcResult result = mockMvc.perform(get("/api/v1/planner/calendar.ics")
                        .param("from", due.minus(1, ChronoUnit.DAYS).toString())
                        .param("to", due.plus(1, ChronoUnit.DAYS).toString())
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/calendar"))
                .andReturn();

        String calendar = result.getResponse().getContentAsString();
        assertThat(calendar).contains("DTSTART:20261215T100000Z");
        assertThat(calendar).contains("SUMMARY:Network TD\\; finish\\, review");
        assertThat(calendar.replace("\r\n", "")).doesNotContain("\n");
    }

    @Test
    void attachmentsRespectPermissionsAndContentValidation() throws Exception {
        User student = createStudent("attachment");
        String studentToken = login(student.getEmail(), TEST_PASSWORD);
        UUID moduleId = createStructure(student, "attachment");
        ActivityResponse activity = createPublishedActivity(
                moduleId,
                "TD",
                "Network TD",
                Instant.now().plus(2, ChronoUnit.DAYS),
                "2",
                "10",
                null
        );

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "brief.pdf",
                "application/pdf",
                "%PDF-1.4\nUniFlow brief".getBytes(StandardCharsets.UTF_8)
        );

        MvcResult uploadResult = mockMvc.perform(multipart("/api/v1/activities/{activityId}/attachments", activity.id())
                        .file(file)
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileName").value("brief.pdf"))
                .andReturn();

        AttachmentResponse attachment = objectMapper.readValue(
                uploadResult.getResponse().getContentAsString(), AttachmentResponse.class);

        mockMvc.perform(get("/api/v1/activities/{activityId}/attachments/{attachmentId}",
                                activity.id(), attachment.id())
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PDF))
                .andExpect(content().bytes(file.getBytes()));

        mockMvc.perform(get("/api/v1/activities/{activityId}/attachments/{attachmentId}",
                                activity.id(), attachment.id())
                        .header("Authorization", bearer(otherTeacherToken)))
                .andExpect(status().isForbidden());

        mockMvc.perform(multipart("/api/v1/activities/{activityId}/attachments", activity.id())
                        .file(file)
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isForbidden());

        MockMultipartFile invalid = new MockMultipartFile(
                "file",
                "malware.exe",
                "application/x-msdownload",
                "MZ".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/api/v1/activities/{activityId}/attachments", activity.id())
                        .file(invalid)
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_FILE_TYPE"));

        MockMultipartFile spoofed = new MockMultipartFile(
                "file",
                "fake.pdf",
                "application/pdf",
                "this is not a pdf".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/api/v1/activities/{activityId}/attachments", activity.id())
                        .file(spoofed)
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_FILE_TYPE"));

        mockMvc.perform(delete("/api/v1/activities/{activityId}/attachments/{attachmentId}",
                                activity.id(), attachment.id())
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/activities/{activityId}/attachments/{attachmentId}",
                                activity.id(), attachment.id())
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ATTACHMENT_NOT_FOUND"));
    }

    @Test
    void publishingCreatesNotificationsThatCanBeMarkedRead() throws Exception {
        User student = createStudent("notification");
        String studentToken = login(student.getEmail(), TEST_PASSWORD);
        UUID moduleId = createStructure(student, "notification");

        createPublishedActivity(
                moduleId,
                "TD",
                "Network TD",
                Instant.now().plus(2, ChronoUnit.DAYS),
                "2",
                "10",
                null
        );

        MvcResult listResult = mockMvc.perform(get("/api/v1/notifications")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].type").value("ACTIVITY_PUBLISHED"))
                .andExpect(jsonPath("$.content[0].read").value(false))
                .andReturn();

        JsonNode list = objectMapper.readTree(listResult.getResponse().getContentAsString());
        UUID notificationId = UUID.fromString(list.path("content").get(0).path("id").asText());

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unread").value(1));

        mockMvc.perform(post("/api/v1/notifications/{notificationId}/read", notificationId)
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unread").value(0));

        User otherStudent = createStudent("notification-other");
        String otherStudentToken = login(otherStudent.getEmail(), TEST_PASSWORD);
        mockMvc.perform(post("/api/v1/modules/{moduleId}/enrollments", moduleId)
                        .header("Authorization", bearer(teacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new EnrollStudentRequest(otherStudent.getId()))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/notifications")
                        .header("Authorization", bearer(otherStudentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(post("/api/v1/notifications/{notificationId}/read", notificationId)
                        .header("Authorization", bearer(otherStudentToken)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOTIFICATION_NOT_FOUND"));

        mockMvc.perform(get("/api/v1/notifications")
                        .param("unreadOnly", "true")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void dashboardQueryCountIsBounded() throws Exception {
        User student = createStudent("query");
        String studentToken = login(student.getEmail(), TEST_PASSWORD);
        UUID moduleId = createStructure(student, "query");
        Instant now = Instant.now();

        createPublishedActivity(moduleId, "TD", "Network TD", now.plus(1, ChronoUnit.DAYS), "2", "10", null);
        createPublishedActivity(moduleId, "TP", "AI TP", now.plus(2, ChronoUnit.DAYS), "3", "20", null);
        createPublishedActivity(moduleId, "PROJECT", "Java project", now.plus(5, ChronoUnit.DAYS), "12", "40", null);
        createPublishedActivity(moduleId, "COURSE", "Database revision", now.plus(4, ChronoUnit.DAYS), "4", "10", null);
        for (int i = 4; i < 20; i++) {
            createPublishedActivity(moduleId, "TD", "Extra TD " + i,
                    now.plus(i, ChronoUnit.DAYS), "1", "5", null);
        }

        mockMvc.perform(get("/api/v1/planner/dashboard")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk());

        SessionFactory sessionFactory = entityManagerFactory.unwrap(SessionFactory.class);
        Statistics statistics = sessionFactory.getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        try {
            mockMvc.perform(get("/api/v1/planner/dashboard")
                            .header("Authorization", bearer(studentToken)))
                    .andExpect(status().isOk());
            assertThat(statistics.getPrepareStatementCount()).isBetween(1L, 10L);
        } finally {
            statistics.setStatisticsEnabled(false);
            statistics.clear();
        }
    }

    @Test
    void adminCannotAccessActivitiesInAnotherSchool() throws Exception {
        String otherAdminToken = createOtherSchoolAdmin();
        User student = createStudent("tenant");
        UUID moduleId = createStructure(student, "tenant");
        Instant now = Instant.now();

        ActivityResponse published = createPublishedActivity(
                moduleId, "TD", "Network TD", now.plus(1, ChronoUnit.DAYS), "2", "10", null);
        ActivityResponse draft = createActivity(
                moduleId, "TD", "Draft TD", now.plus(2, ChronoUnit.DAYS), "2", "10", null);

        mockMvc.perform(get("/api/v1/activities/{activityId}", published.id())
                        .header("Authorization", bearer(otherAdminToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        mockMvc.perform(post("/api/v1/activities/{activityId}/publish", draft.id())
                        .header("Authorization", bearer(otherAdminToken)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/activities/{activityId}/attachments", published.id())
                        .header("Authorization", bearer(otherAdminToken)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/activities")
                        .header("Authorization", bearer(otherAdminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void activityStateTransitionsAndCrudEndpointsAreGuarded() throws Exception {
        User student = createStudent("states");
        UUID moduleId = createStructure(student, "states");
        Instant now = Instant.now();

        ActivityResponse created = createActivity(
                moduleId, "TD", "Original title", now.plus(1, ChronoUnit.DAYS), "2", "10", null);

        mockMvc.perform(put("/api/v1/activities/{activityId}", created.id())
                        .header("Authorization", bearer(teacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(activityRequest(
                                "TD", "Updated title", now.plus(2, ChronoUnit.DAYS), "3", "20", null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated title"));

        mockMvc.perform(post("/api/v1/activities/{activityId}/close", created.id())
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_ACTIVITY_STATE"));

        publish(created.id());

        mockMvc.perform(post("/api/v1/activities/{activityId}/publish", created.id())
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/v1/activities/{activityId}", created.id())
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/v1/activities/{activityId}/close", created.id())
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));

        mockMvc.perform(post("/api/v1/activities/{activityId}/archive", created.id())
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ARCHIVED"));

        mockMvc.perform(delete("/api/v1/activities/{activityId}", created.id())
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isConflict());

        String studentToken = login(student.getEmail(), TEST_PASSWORD);
        ActivityResponse visible = createPublishedActivity(
                moduleId, "TD", "Visible TD", now.plus(3, ChronoUnit.DAYS), "2", "10", null);
        mockMvc.perform(get("/api/v1/activities/{activityId}/attachments", visible.id())
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(get("/api/v1/planner/modules")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(moduleId.toString()));

        mockMvc.perform(get("/api/v1/planner/calendar")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void longTitlesDoNotBreakPublishNotifications() throws Exception {
        User student = createStudent("long-title");
        String studentToken = login(student.getEmail(), TEST_PASSWORD);
        UUID moduleId = createStructure(student, "long-title");
        String longTitle = "X".repeat(200);

        createPublishedActivity(moduleId, "TD", longTitle,
                Instant.now().plus(1, ChronoUnit.DAYS), "2", "10", null);

        MvcResult result = mockMvc.perform(get("/api/v1/notifications")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andReturn();
        JsonNode notification = objectMapper.readTree(result.getResponse().getContentAsString())
                .path("content").get(0);
        assertThat(notification.path("title").asText()).hasSizeLessThanOrEqualTo(200);
    }

    private String createOtherSchoolAdmin() throws Exception {
        School school = schoolRepository.save(new School(
                "OTHER-" + UUID.randomUUID().toString().substring(0, 8), "Other School", "UTC"));
        User admin = new User(
                school.getId(),
                "other-admin-" + UUID.randomUUID().toString().substring(0, 8) + "@uniflow.edu",
                passwordEncoder.encode(TEST_PASSWORD),
                "Other",
                "Admin"
        );
        admin.addRole(roleRepository.findByCode("ADMIN").orElseThrow());
        User saved = userRepository.save(admin);
        return login(saved.getEmail(), TEST_PASSWORD);
    }

    private ActivityResponse createPublishedActivity(
            UUID moduleId,
            String type,
            String title,
            Instant dueAt,
            String estimatedHours,
            String weight,
            Integer manualPriority
    ) throws Exception {
        ActivityResponse draft = createActivity(moduleId, type, title, dueAt, estimatedHours, weight, manualPriority);
        return publish(draft.id());
    }

    private ActivityResponse createActivity(
            UUID moduleId,
            String type,
            String title,
            Instant dueAt,
            String estimatedHours,
            String weight,
            Integer manualPriority
    ) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/modules/{moduleId}/activities", moduleId)
                        .header("Authorization", bearer(teacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(activityRequest(
                                type, title, dueAt, estimatedHours, weight, manualPriority))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readValue(result.getResponse().getContentAsString(), ActivityResponse.class);
    }

    private ActivityResponse publish(UUID activityId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/activities/{activityId}/publish", activityId)
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readValue(result.getResponse().getContentAsString(), ActivityResponse.class);
    }

    private ActivityRequest activityRequest(
            String type,
            String title,
            Instant dueAt,
            String estimatedHours,
            String weight,
            Integer manualPriority
    ) {
        boolean project = "PROJECT".equals(type);
        return new ActivityRequest(
                type,
                title,
                "Integration test activity",
                null,
                dueAt,
                new BigDecimal(estimatedHours),
                new BigDecimal(weight),
                manualPriority,
                project ? Boolean.TRUE : null,
                project ? 4 : null
        );
    }

    private UUID createStructure(User student, String suffix) throws Exception {
        CreateAcademicYearRequest yearRequest = new CreateAcademicYearRequest(
                "AY-" + UUID.randomUUID().toString().substring(0, 8),
                LocalDate.now().minusMonths(2),
                LocalDate.now().plusMonths(8),
                true
        );
        MvcResult yearResult = mockMvc.perform(post("/api/v1/academic-years")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(yearRequest)))
                .andExpect(status().isOk())
                .andReturn();
        UUID yearId = UUID.fromString(objectMapper.readTree(
                yearResult.getResponse().getContentAsString()).get("id").asText());

        CreateSemesterRequest semesterRequest = new CreateSemesterRequest(
                1,
                LocalDate.now().minusMonths(1),
                LocalDate.now().plusMonths(5),
                true
        );
        MvcResult semesterResult = mockMvc.perform(post("/api/v1/academic-years/{yearId}/semesters", yearId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(semesterRequest)))
                .andExpect(status().isOk())
                .andReturn();
        UUID semesterId = UUID.fromString(objectMapper.readTree(
                semesterResult.getResponse().getContentAsString()).get("id").asText());

        CreateModuleRequest moduleRequest = new CreateModuleRequest(
                "MOD-" + UUID.randomUUID().toString().substring(0, 8),
                "Module " + suffix,
                "Integration test module",
                6,
                teacher.getId()
        );
        MvcResult moduleResult = mockMvc.perform(post("/api/v1/semesters/{semesterId}/modules", semesterId)
                        .header("Authorization", bearer(teacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(moduleRequest)))
                .andExpect(status().isOk())
                .andReturn();
        UUID moduleId = UUID.fromString(objectMapper.readTree(
                moduleResult.getResponse().getContentAsString()).get("id").asText());

        mockMvc.perform(post("/api/v1/modules/{moduleId}/enrollments", moduleId)
                        .header("Authorization", bearer(teacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new EnrollStudentRequest(student.getId()))))
                .andExpect(status().isOk());

        return moduleId;
    }

    private User ensureUser(String email, String roleCode, String firstName, String lastName) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseGet(() -> {
                    User user = new User(
                            schoolId,
                            email,
                            passwordEncoder.encode(TEST_PASSWORD),
                            firstName,
                            lastName
                    );
                    user.addRole(roleRepository.findByCode(roleCode).orElseThrow());
                    return userRepository.save(user);
                });
    }

    private User createStudent(String suffix) {
        User student = new User(
                schoolId,
                "student-" + suffix + "-" + UUID.randomUUID().toString().substring(0, 8) + "@uniflow.edu",
                passwordEncoder.encode(TEST_PASSWORD),
                "Test",
                "Student"
        );
        student.addRole(roleRepository.findByCode("STUDENT").orElseThrow());
        return userRepository.save(student);
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readValue(
                result.getResponse().getContentAsString(), TokenResponse.class).accessToken();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
