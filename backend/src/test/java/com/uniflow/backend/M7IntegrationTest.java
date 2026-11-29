package com.uniflow.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.uniflow.backend.academic.domain.AcademicYear;
import com.uniflow.backend.academic.domain.Enrollment;
import com.uniflow.backend.academic.domain.Module;
import com.uniflow.backend.academic.domain.ModuleStatus;
import com.uniflow.backend.academic.domain.School;
import com.uniflow.backend.academic.domain.Semester;
import com.uniflow.backend.academic.infrastructure.AcademicYearRepository;
import com.uniflow.backend.academic.infrastructure.EnrollmentRepository;
import com.uniflow.backend.academic.infrastructure.ModuleRepository;
import com.uniflow.backend.academic.infrastructure.SchoolRepository;
import com.uniflow.backend.academic.infrastructure.SemesterRepository;
import com.uniflow.backend.identity.domain.Role;
import com.uniflow.backend.identity.domain.User;
import com.uniflow.backend.identity.infrastructure.RoleRepository;
import com.uniflow.backend.identity.infrastructure.UserRepository;
import com.uniflow.shared.dto.ActivityRequest;
import com.uniflow.shared.dto.ActivityResponse;
import com.uniflow.shared.dto.AuditLogResponse;
import com.uniflow.shared.dto.LoginRequest;
import com.uniflow.shared.dto.NotificationEvent;
import com.uniflow.shared.dto.NotificationPreferenceRequest;
import com.uniflow.shared.dto.PageResponse;
import com.uniflow.shared.dto.StudyPlanResponse;
import com.uniflow.shared.dto.TokenResponse;
import com.uniflow.shared.dto.UnreadCountResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Testcontainers
class M7IntegrationTest {

    private static final String TEST_PASSWORD = "Test1234!";

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @LocalServerPort
    int port;

    @Autowired
    MockMvc mockMvc;
    @Autowired
    ObjectMapper objectMapper;
    @Autowired
    UserRepository userRepository;
    @Autowired
    RoleRepository roleRepository;
    @Autowired
    SchoolRepository schoolRepository;
    @Autowired
    PasswordEncoder passwordEncoder;
    @Autowired
    AcademicYearRepository academicYearRepository;
    @Autowired
    SemesterRepository semesterRepository;
    @Autowired
    ModuleRepository moduleRepository;
    @Autowired
    EnrollmentRepository enrollmentRepository;

    @Test
    void notificationDeliveryPreferencesSchedulerAuditAndPermissions() throws Exception {
        User teacher = ensureUser("m7-teacher@uniflow.edu", "TEACHER", "M7", "Teacher");
        User student = ensureUser("m7-student@uniflow.edu", "STUDENT", "M7", "Student");
        UUID moduleId = createStructure(teacher, student);
        String teacherToken = login("m7-teacher@uniflow.edu", TEST_PASSWORD);
        String studentToken = login("m7-student@uniflow.edu", TEST_PASSWORD);

        mockMvc.perform(get("/api/v1/notifications/preferences").header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk());

        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<NotificationEvent> received = new AtomicReference<>();
        AtomicReference<Instant> receivedAt = new AtomicReference<>();

        boolean unauthorizedRejected = false;
        try {
            HttpClient.newHttpClient().newWebSocketBuilder()
                    .buildAsync(URI.create("ws://localhost:" + port + "/ws/notifications"),
                            new WebSocketListener(new CountDownLatch(1), new AtomicReference<>(), new AtomicReference<>()))
                    .get(5, TimeUnit.SECONDS);
        } catch (Exception exception) {
            unauthorizedRejected = true;
        }
        assertThat(unauthorizedRejected).isTrue();
        WebSocket socket = HttpClient.newHttpClient().newWebSocketBuilder()
                .header("Authorization", bearer(studentToken))
                .buildAsync(URI.create("ws://localhost:" + port + "/ws/notifications"),
                        new WebSocketListener(latch, received, receivedAt)).get(5, TimeUnit.SECONDS);
        socket.request(1);

        Instant sentAt = Instant.now();
        UUID firstActivity = createAndPublishActivity(teacherToken, moduleId, "M7 WebSocket Activity");
        assertThat(latch.await(2, TimeUnit.SECONDS)).isTrue();
        assertThat(receivedAt.get()).isNotNull();
        assertThat(Duration.between(sentAt, receivedAt.get()).toMillis()).isLessThan(2000);
        assertThat(received.get()).isNotNull();
        assertThat(received.get().type()).isEqualTo("ACTIVITY_PUBLISHED");
        assertThat(received.get().payload()).containsEntry("activityId", firstActivity.toString());
        long firstCount = unreadCount(studentToken);
        assertThat(firstCount).isGreaterThanOrEqualTo(1);

        updatePreferences(studentToken, new NotificationPreferenceRequest("UTC", null, null, false,
                List.of("ACTIVITY_PUBLISHED")));
        createAndPublishActivity(teacherToken, moduleId, "M7 Muted Activity");
        assertThat(unreadCount(studentToken)).isEqualTo(firstCount);

        updatePreferences(studentToken, new NotificationPreferenceRequest("UTC", "00:00", "23:59", false,
                List.of()));
        createAndPublishActivity(teacherToken, moduleId, "M7 Quiet Activity");
        assertThat(unreadCount(studentToken)).isEqualTo(firstCount);

        MvcResult scheduleResult = mockMvc.perform(get("/api/v1/planner/schedule")
                        .param("hoursPerDay", "1").param("days", "2")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andReturn();
        StudyPlanResponse plan = objectMapper.readValue(
                scheduleResult.getResponse().getContentAsString(), StudyPlanResponse.class);
        assertThat(plan.days()).allSatisfy(day -> assertThat(day.plannedHours())
                .isLessThanOrEqualTo(BigDecimal.ONE));
        assertThat(plan.collisions()).isNotEmpty();

        String adminToken = login("admin@uniflow.edu", "Admin1234!");
        MvcResult auditResult = mockMvc.perform(get("/api/v1/audit-logs")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andReturn();
        PageResponse<AuditLogResponse> logs = objectMapper.readValue(auditResult.getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructParametricType(PageResponse.class, AuditLogResponse.class));
        assertThat(logs.content()).anySatisfy(log -> assertThat(log.action()).isEqualTo("LOGIN"));

        mockMvc.perform(get("/api/v1/audit-logs").header("Authorization", bearer(studentToken)))
                .andExpect(status().isForbidden());

        User otherAdmin = createOtherSchoolAdmin();
        String otherToken = login(otherAdmin.getEmail(), TEST_PASSWORD);
        mockMvc.perform(get("/api/v1/audit-logs").header("Authorization", bearer(otherToken)))
                .andExpect(status().isOk())
                .andReturn();
        MvcResult otherLogs = mockMvc.perform(get("/api/v1/audit-logs")
                        .header("Authorization", bearer(otherToken)))
                .andExpect(status().isOk())
                .andReturn();
        PageResponse<AuditLogResponse> otherContent = objectMapper.readValue(
                otherLogs.getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructParametricType(PageResponse.class, AuditLogResponse.class));
        assertThat(otherContent.content()).allSatisfy(log -> assertThat(log.schoolId()).isNotEqualTo(
                student.getSchoolId()));
        mockMvc.perform(get("/api/v1/planner/schedule").param("moduleId", moduleId.toString())
                        .header("Authorization", bearer(otherToken)))
                .andExpect(status().isNotFound());

        socket.sendClose(WebSocket.NORMAL_CLOSURE, "done").get();
    }

    private void updatePreferences(String token, NotificationPreferenceRequest request) throws Exception {
        mockMvc.perform(put("/api/v1/notifications/preferences")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    private long unreadCount(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readValue(result.getResponse().getContentAsString(), UnreadCountResponse.class).unread();
    }

    private UUID createAndPublishActivity(String token, UUID moduleId, String title) throws Exception {
        ActivityRequest request = new ActivityRequest(
                "EXAM", title, "M7 test activity", Instant.now().plusSeconds(3600),
                Instant.now().plusSeconds(7200), new BigDecimal("2.00"), new BigDecimal("10.00"),
                1, false, null);
        MvcResult created = mockMvc.perform(post("/api/v1/modules/{moduleId}/activities", moduleId)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();
        ActivityResponse activity = objectMapper.readValue(
                created.getResponse().getContentAsString(), ActivityResponse.class);
        mockMvc.perform(post("/api/v1/activities/{id}/publish", activity.id())
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk());
        return activity.id();
    }

    private UUID createStructure(User teacher, User student) {
        School school = schoolRepository.findByCode("DEFAULT").orElseThrow();
        AcademicYear year = academicYearRepository.save(new AcademicYear(
                school.getId(), "M7", LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31), true));
        Semester semester = semesterRepository.save(new Semester(
                year.getId(), (short) 1, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 30), true));
        Module module = new Module(school.getId(), semester.getId(),
                "M7-" + UUID.randomUUID().toString().substring(0, 8), "M7 Module", "M7 test", (short) 6,
                teacher.getId());
        module.setStatus(ModuleStatus.ACTIVE);
        Module saved = moduleRepository.save(module);
        enrollmentRepository.save(new Enrollment(saved.getId(), student.getId()));
        return saved.getId();
    }

    private User ensureUser(String email, String roleCode, String firstName, String lastName) {
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            School school = schoolRepository.findByCode("DEFAULT").orElseThrow();
            Role role = roleRepository.findByCode(roleCode).orElseThrow();
            User user = new User(school.getId(), email, passwordEncoder.encode(TEST_PASSWORD), firstName, lastName);
            user.addRole(role);
            return userRepository.save(user);
        });
    }

    private User createOtherSchoolAdmin() {
        School school = schoolRepository.findByCode("OTHER-M7")
                .orElseGet(() -> schoolRepository.save(new School("OTHER-M7", "Other M7 School", "UTC")));
        String email = "m7-other-admin@uniflow.edu";
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            Role role = roleRepository.findByCode("ADMIN").orElseThrow();
            User user = new User(school.getId(), email, passwordEncoder.encode(TEST_PASSWORD), "Other", "Admin");
            user.addRole(role);
            return userRepository.save(user);
        });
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

    private final class WebSocketListener implements WebSocket.Listener {

        private final CountDownLatch latch;
        private final AtomicReference<NotificationEvent> received;
        private final AtomicReference<Instant> receivedAt;
        private final StringBuilder text = new StringBuilder();

        private WebSocketListener(CountDownLatch latch, AtomicReference<NotificationEvent> received,
                                  AtomicReference<Instant> receivedAt) {
            this.latch = latch;
            this.received = received;
            this.receivedAt = receivedAt;
        }

        @Override
        public void onOpen(WebSocket webSocket) {
            webSocket.request(1);
        }

        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            text.append(data);
            if (last) {
                try {
                    NotificationEvent event = objectMapper.readValue(text.toString(), NotificationEvent.class);
                    if (!"PONG".equals(event.type())) {
                        received.set(event);
                        receivedAt.set(Instant.now());
                        latch.countDown();
                    }
                } catch (Exception ignored) {
                }
                text.setLength(0);
            }
            webSocket.request(1);
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            latch.countDown();
        }

        @Override
        public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
            return CompletableFuture.completedFuture(null);
        }
    }
}
