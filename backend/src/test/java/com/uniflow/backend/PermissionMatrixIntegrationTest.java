package com.uniflow.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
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
import com.uniflow.backend.notification.domain.Notification;
import com.uniflow.backend.notification.infrastructure.NotificationRepository;
import com.uniflow.shared.dto.AuditLogResponse;
import com.uniflow.shared.dto.LoginRequest;
import com.uniflow.shared.dto.NotificationResponse;
import com.uniflow.shared.dto.PageResponse;
import com.uniflow.shared.dto.TokenResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class PermissionMatrixIntegrationTest {

    private static final String PASSWORD = "Test1234!";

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
    @Autowired
    NotificationRepository notificationRepository;

    private String adminToken;
    private String teacherToken;
    private String studentAToken;
    private String studentBToken;
    private String otherAdminToken;
    private UUID moduleId;
    private UUID studentAId;
    private School school;

    @BeforeEach
    void setUp() throws Exception {
        school = schoolRepository.findByCode("DEFAULT").orElseThrow();
        User admin = userRepository.findByEmailIgnoreCase("admin@uniflow.edu").orElseThrow();
        User teacher = ensureUser("pm-teacher@uniflow.edu", "TEACHER");
        User studentA = ensureUser("pm-student-a@uniflow.edu", "STUDENT");
        User studentB = ensureUser("pm-student-b@uniflow.edu", "STUDENT");
        studentAId = studentA.getId();
        moduleId = createModule(teacher, studentA, studentB);
        adminToken = login(admin.getEmail(), "Admin1234!");
        teacherToken = login(teacher.getEmail(), PASSWORD);
        studentAToken = login(studentA.getEmail(), PASSWORD);
        studentBToken = login(studentB.getEmail(), PASSWORD);
        otherAdminToken = login(createOtherAdmin().getEmail(), PASSWORD);
    }

    @Test
    void auditLogsAreAdminOnlyAndSchoolScoped() throws Exception {
        mockMvc.perform(get("/api/v1/audit-logs").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/audit-logs").header("Authorization", bearer(teacherToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/audit-logs").header("Authorization", bearer(studentAToken)))
                .andExpect(status().isForbidden());
        MvcResult result = mockMvc.perform(get("/api/v1/audit-logs")
                        .header("Authorization", bearer(otherAdminToken)))
                .andExpect(status().isOk())
                .andReturn();
        PageResponse<AuditLogResponse> page = objectMapper.readValue(result.getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructParametricType(PageResponse.class, AuditLogResponse.class));
        assertThat(page.content()).allSatisfy(log -> assertThat(log.schoolId()).isNotEqualTo(school.getId()));
    }

    @Test
    void preferencesAndSchedulerAreAuthenticatedPerUser() throws Exception {
        for (String token : new String[]{adminToken, teacherToken, studentAToken}) {
            mockMvc.perform(get("/api/v1/notifications/preferences").header("Authorization", bearer(token)))
                    .andExpect(status().isOk());
            mockMvc.perform(get("/api/v1/planner/schedule").header("Authorization", bearer(token)))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(get("/api/v1/planner/schedule").param("moduleId", moduleId.toString())
                        .header("Authorization", bearer(otherAdminToken)))
                .andExpect(status().isNotFound());
    }

    @Test
    void notificationInboxIsOwnerIsolated() throws Exception {
        Notification notification = notificationRepository.saveAndFlush(new Notification(
                school.getId(), studentAId, null, "TEST", "Private", "Only for A", "{}", Instant.now(), null));
        MvcResult result = mockMvc.perform(get("/api/v1/notifications")
                        .header("Authorization", bearer(studentAToken)))
                .andExpect(status().isOk())
                .andReturn();
        PageResponse<NotificationResponse> page = objectMapper.readValue(result.getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructParametricType(PageResponse.class, NotificationResponse.class));
        assertThat(page.content()).extracting(NotificationResponse::id).contains(notification.getId());
        mockMvc.perform(post("/api/v1/notifications/{id}/read", notification.getId())
                        .header("Authorization", bearer(studentBToken)))
                .andExpect(status().isNotFound());
    }

    private UUID createModule(User teacher, User studentA, User studentB) {
        AcademicYear year = academicYearRepository.save(new AcademicYear(
                school.getId(), "PM7-" + UUID.randomUUID().toString().substring(0, 6),
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), true));
        Semester semester = semesterRepository.save(new Semester(
                year.getId(), (short) 1, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 30), true));
        Module module = new Module(school.getId(), semester.getId(),
                "PM7-" + UUID.randomUUID().toString().substring(0, 5), "Permission Module", "PM", (short) 6,
                teacher.getId());
        module.setStatus(ModuleStatus.ACTIVE);
        Module saved = moduleRepository.save(module);
        enrollmentRepository.save(new Enrollment(saved.getId(), studentA.getId()));
        enrollmentRepository.save(new Enrollment(saved.getId(), studentB.getId()));
        return saved.getId();
    }

    private User ensureUser(String email, String roleCode) {
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            Role role = roleRepository.findByCode(roleCode).orElseThrow();
            User user = new User(school.getId(), email, passwordEncoder.encode(PASSWORD), "PM", roleCode);
            user.addRole(role);
            return userRepository.save(user);
        });
    }

    private User createOtherAdmin() {
        School other = schoolRepository.findByCode("PM-OTHER")
                .orElseGet(() -> schoolRepository.save(new School("PM-OTHER", "Other PM School", "UTC")));
        String email = "pm-other-admin@uniflow.edu";
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            Role role = roleRepository.findByCode("ADMIN").orElseThrow();
            User user = new User(other.getId(), email, passwordEncoder.encode(PASSWORD), "Other", "Admin");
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
}
