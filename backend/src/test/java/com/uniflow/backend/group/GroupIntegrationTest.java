package com.uniflow.backend.group;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.uniflow.backend.identity.domain.User;
import com.uniflow.backend.identity.infrastructure.RoleRepository;
import com.uniflow.backend.identity.infrastructure.UserRepository;
import com.uniflow.shared.dto.ActivityRequest;
import com.uniflow.shared.dto.ActivityResponse;
import com.uniflow.shared.dto.CreateAcademicYearRequest;
import com.uniflow.shared.dto.CreateModuleRequest;
import com.uniflow.shared.dto.CreateSemesterRequest;
import com.uniflow.shared.dto.EnrollStudentRequest;
import com.uniflow.shared.dto.GroupProgressResponse;
import com.uniflow.shared.dto.GroupRequest;
import com.uniflow.shared.dto.GroupResponse;
import com.uniflow.shared.dto.JoinGroupRequest;
import com.uniflow.shared.dto.LoginRequest;
import com.uniflow.shared.dto.TaskCommentRequest;
import com.uniflow.shared.dto.TaskCommentResponse;
import com.uniflow.shared.dto.TaskRequest;
import com.uniflow.shared.dto.TaskResponse;
import com.uniflow.shared.dto.TokenResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class GroupIntegrationTest {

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

    private UUID schoolId;
    private String adminToken;
    private User teacher;
    private String teacherToken;
    private User studentA;
    private User studentB;
    private User studentC;
    private String studentAToken;
    private String studentBToken;
    private String studentCToken;

    @BeforeEach
    void setUp() throws Exception {
        adminToken = login("admin@uniflow.edu", "Admin1234!");
        schoolId = userRepository.findByEmailIgnoreCase("admin@uniflow.edu").orElseThrow().getSchoolId();
        teacher = ensureUser("group.teacher@uniflow.edu", "TEACHER", "Group", "Teacher");
        teacherToken = login(teacher.getEmail(), TEST_PASSWORD);
        studentA = ensureUser("group.a@uniflow.edu", "STUDENT", "Group", "A");
        studentB = ensureUser("group.b@uniflow.edu", "STUDENT", "Group", "B");
        studentC = ensureUser("group.c@uniflow.edu", "STUDENT", "Group", "C");
        studentAToken = login(studentA.getEmail(), TEST_PASSWORD);
        studentBToken = login(studentB.getEmail(), TEST_PASSWORD);
        studentCToken = login(studentC.getEmail(), TEST_PASSWORD);
    }

    @Test
    void groupLifecycleWeightedProgressAndPermissions() throws Exception {
        UUID moduleId = createStructure(List.of(studentA, studentB, studentC));
        UUID projectId = createPublishedProject(moduleId);

        GroupResponse group = createGroup(studentAToken, projectId, "Group Alpha");
        assertThat(group.inviteCode()).matches("[A-Z2-9]{8}");
        assertThat(group.leaderId()).isEqualTo(studentA.getId());
        assertThat(group.memberCount()).isEqualTo(1);

        join(studentBToken, group.id(), group.inviteCode());
        join(studentCToken, group.id(), group.inviteCode());

        mockMvc.perform(post("/api/v1/groups/{groupId}/join", group.id())
                        .header("Authorization", bearer(studentBToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new JoinGroupRequest(group.inviteCode()))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVITE_CODE_ALREADY_USED"));

        User outsider = ensureUser("group.outsider@uniflow.edu", "STUDENT", "Group", "Outsider");
        String outsiderToken = login(outsider.getEmail(), TEST_PASSWORD);
        mockMvc.perform(get("/api/v1/groups/{groupId}", group.id())
                        .header("Authorization", bearer(outsiderToken)))
                .andExpect(status().isForbidden());

        createTask(teacherToken, group.id(), "Database design", "20", "COMPLETED", 100);
        createTask(teacherToken, group.id(), "Backend", "40", "IN_PROGRESS", 50);
        createTask(teacherToken, group.id(), "Frontend", "25", "COMPLETED", 100);
        createTask(teacherToken, group.id(), "Testing", "15", "PENDING", 0);

        mockMvc.perform(post("/api/v1/groups/{groupId}/activate", group.id())
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        MvcResult progressResult = mockMvc.perform(get("/api/v1/groups/{groupId}/progress", group.id())
                        .header("Authorization", bearer(studentAToken)))
                .andExpect(status().isOk())
                .andReturn();
        GroupProgressResponse progress = objectMapper.readValue(
                progressResult.getResponse().getContentAsString(), GroupProgressResponse.class);
        assertThat(progress.studentProgress()).isEqualByComparingTo("0.65");
        assertThat(progress.totalWeight()).isEqualByComparingTo("100.00");
        assertThat(progress.taskCount()).isEqualTo(4);

        mockMvc.perform(get("/api/v1/groups/{groupId}/tasks", group.id())
                        .header("Authorization", bearer(outsiderToken)))
                .andExpect(status().isForbidden());

        List<TaskResponse> tasks = listTasks(studentAToken, group.id());
        assertThat(tasks).hasSize(4);
        UUID taskId = tasks.stream().filter(task -> task.title().equals("Backend")).findFirst().orElseThrow().id();

        MvcResult commentResult = mockMvc.perform(post("/api/v1/tasks/{taskId}/comments", taskId)
                        .header("Authorization", bearer(studentBToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TaskCommentRequest("Almost done", null))))
                .andExpect(status().isOk())
                .andReturn();
        TaskCommentResponse comment = objectMapper.readValue(
                commentResult.getResponse().getContentAsString(), TaskCommentResponse.class);
        assertThat(comment.body()).isEqualTo("Almost done");

        mockMvc.perform(get("/api/v1/tasks/{taskId}/comments", taskId)
                        .header("Authorization", bearer(outsiderToken)))
                .andExpect(status().isForbidden());

        assertOptimisticLocking(taskId);
    }

    @Test
    void activationRejectsWeightsThatDoNotSumToOneHundred() throws Exception {
        UUID moduleId = createStructure(List.of(studentA));
        UUID projectId = createPublishedProject(moduleId);
        GroupResponse group = createGroup(studentAToken, projectId, "Group Beta");

        createTask(teacherToken, group.id(), "Database design", "20", "COMPLETED", 100);
        createTask(teacherToken, group.id(), "Backend", "30", "PENDING", 0);
        createTask(teacherToken, group.id(), "Frontend", "25", "PENDING", 0);
        createTask(teacherToken, group.id(), "Testing", "15", "PENDING", 0);

        mockMvc.perform(post("/api/v1/groups/{groupId}/activate", group.id())
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("TASK_WEIGHTS_MUST_SUM_TO_100"));
    }

    @Test
    void studentCannotManageAnotherGroupsTasks() throws Exception {
        UUID moduleId = createStructure(List.of(studentA, studentB));
        UUID projectId = createPublishedProject(moduleId);
        GroupResponse groupA = createGroup(studentAToken, projectId, "Group Gamma");
        GroupResponse groupB = createGroup(studentBToken, projectId, "Group Delta");
        TaskResponse task = createTask(studentAToken, groupA.id(), "Backend", "100", "PENDING", 0);

        mockMvc.perform(put("/api/v1/tasks/{taskId}", task.id())
                        .header("Authorization", bearer(studentBToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(taskRequest("Stolen", "100", "PENDING", 0))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        mockMvc.perform(get("/api/v1/groups/{groupId}/tasks", groupB.id())
                        .header("Authorization", bearer(studentAToken)))
                .andExpect(status().isForbidden());
    }

    @Test
    void inviteCodeExpiryIsEnforced() throws Exception {
        UUID moduleId = createStructure(List.of(studentA, studentB));
        UUID projectId = createPublishedProject(moduleId);
        MvcResult created = mockMvc.perform(post("/api/v1/projects/{activityId}/groups", projectId)
                        .header("Authorization", bearer(studentAToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new GroupRequest(
                                "Expired group", Instant.now().minusSeconds(60)))))
                .andExpect(status().isOk())
                .andReturn();
        GroupResponse group = objectMapper.readValue(
                created.getResponse().getContentAsString(), GroupResponse.class);

        mockMvc.perform(post("/api/v1/groups/{groupId}/join", group.id())
                        .header("Authorization", bearer(studentBToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new JoinGroupRequest(group.inviteCode()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVITE_CODE_EXPIRED"));
    }

    @Test
    void leaderIsPromotedWhenLeaderLeaves() throws Exception {
        UUID moduleId = createStructure(List.of(studentA, studentB));
        UUID projectId = createPublishedProject(moduleId);
        GroupResponse group = createGroup(studentAToken, projectId, "Group Leaders");
        join(studentBToken, group.id(), group.inviteCode());

        mockMvc.perform(post("/api/v1/groups/{groupId}/leave", group.id())
                        .header("Authorization", bearer(studentAToken)))
                .andExpect(status().isOk());

        MvcResult membersResult = mockMvc.perform(get("/api/v1/groups/{groupId}/members", group.id())
                        .header("Authorization", bearer(studentBToken)))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(membersResult.getResponse().getContentAsString())
                .contains("\"role\":\"LEADER\"")
                .doesNotContain(studentA.getId().toString());
    }

    @Test
    void studentsCannotApproveTasksButCanResolveInviteCodes() throws Exception {
        UUID moduleId = createStructure(List.of(studentA, studentB));
        UUID projectId = createPublishedProject(moduleId);
        GroupResponse group = createGroup(studentAToken, projectId, "Group Roles");
        TaskResponse task = createTask(teacherToken, group.id(), "Backend", "100", "PENDING", 0);

        mockMvc.perform(put("/api/v1/tasks/{taskId}", task.id())
                        .header("Authorization", bearer(studentAToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(taskRequest("Backend", "100", "APPROVED", 100))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        mockMvc.perform(post("/api/v1/groups/resolve-invite")
                        .header("Authorization", bearer(studentBToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new JoinGroupRequest(group.inviteCode()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(group.id().toString()));

        mockMvc.perform(post("/api/v1/groups/resolve-invite")
                        .header("Authorization", bearer(teacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new JoinGroupRequest(group.inviteCode()))))
                .andExpect(status().isForbidden());
    }

    @Test
    void enrolledNonMemberCannotReadGroup() throws Exception {
        User outsider = ensureUser("group.enrolled.outsider@uniflow.edu", "STUDENT", "Enrolled", "Outsider");
        UUID moduleId = createStructure(List.of(studentA, outsider));
        UUID projectId = createPublishedProject(moduleId);
        GroupResponse group = createGroup(studentAToken, projectId, "Group Private");

        mockMvc.perform(get("/api/v1/groups/{groupId}", group.id())
                        .header("Authorization", bearer(login(outsider.getEmail(), TEST_PASSWORD))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }

    private void assertOptimisticLocking(UUID taskId) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<Integer> first = executor.submit(() -> {
                start.await();
                return updateStatus(taskId, "Backend v2");
            });
            Future<Integer> second = executor.submit(() -> {
                start.await();
                return updateStatus(taskId, "Backend v3");
            });
            start.countDown();
            assertThat(List.of(first.get(), second.get())).containsExactlyInAnyOrder(200, 409);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new AssertionError(exception);
        } finally {
            executor.shutdownNow();
        }
    }

    private int updateStatus(UUID taskId, String title) throws Exception {
        return mockMvc.perform(put("/api/v1/tasks/{taskId}", taskId)
                        .header("Authorization", bearer(teacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(taskRequest(title, "40", "IN_PROGRESS", 50))))
                .andReturn().getResponse().getStatus();
    }

    private GroupResponse createGroup(String token, UUID projectId, String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/projects/{activityId}/groups", projectId)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new GroupRequest(name, null))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readValue(result.getResponse().getContentAsString(), GroupResponse.class);
    }

    private void join(String token, UUID groupId, String code) throws Exception {
        mockMvc.perform(post("/api/v1/groups/{groupId}/join", groupId)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new JoinGroupRequest(code.toLowerCase()))))
                .andExpect(status().isOk());
    }

    private TaskResponse createTask(String token, UUID groupId, String title, String weight,
                                    String status, int progress) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/groups/{groupId}/tasks", groupId)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(taskRequest(title, weight, status, progress))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readValue(result.getResponse().getContentAsString(), TaskResponse.class);
    }

    private TaskRequest taskRequest(String title, String weight, String status, int progress) {
        return new TaskRequest(
                title,
                "Integration test task",
                null,
                status,
                progress,
                new BigDecimal(weight),
                BigDecimal.ONE,
                Instant.now().plus(5, ChronoUnit.DAYS),
                false,
                null,
                null
        );
    }

    private List<TaskResponse> listTasks(String token, UUID groupId) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/groups/{groupId}/tasks", groupId)
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readValue(result.getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, TaskResponse.class));
    }

    private UUID createPublishedProject(UUID moduleId) throws Exception {
        ActivityRequest request = new ActivityRequest(
                "PROJECT",
                "Java project",
                "Build the academic command center",
                null,
                Instant.now().plus(10, ChronoUnit.DAYS),
                new BigDecimal("12"),
                new BigDecimal("40"),
                null,
                true,
                5
        );
        MvcResult created = mockMvc.perform(post("/api/v1/modules/{moduleId}/activities", moduleId)
                        .header("Authorization", bearer(teacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();
        ActivityResponse activity = objectMapper.readValue(
                created.getResponse().getContentAsString(), ActivityResponse.class);
        mockMvc.perform(post("/api/v1/activities/{activityId}/publish", activity.id())
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk());
        return activity.id();
    }

    private UUID createStructure(List<User> students) throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        CreateAcademicYearRequest yearRequest = new CreateAcademicYearRequest(
                "AY-" + suffix, LocalDate.now().minusMonths(2), LocalDate.now().plusMonths(8), true);
        MvcResult yearResult = mockMvc.perform(post("/api/v1/academic-years")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(yearRequest)))
                .andExpect(status().isOk())
                .andReturn();
        UUID yearId = UUID.fromString(objectMapper.readTree(
                yearResult.getResponse().getContentAsString()).get("id").asText());

        CreateSemesterRequest semesterRequest = new CreateSemesterRequest(
                1, LocalDate.now().minusMonths(1), LocalDate.now().plusMonths(5), true);
        MvcResult semesterResult = mockMvc.perform(post("/api/v1/academic-years/{yearId}/semesters", yearId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(semesterRequest)))
                .andExpect(status().isOk())
                .andReturn();
        UUID semesterId = UUID.fromString(objectMapper.readTree(
                semesterResult.getResponse().getContentAsString()).get("id").asText());

        CreateModuleRequest moduleRequest = new CreateModuleRequest(
                "MOD-" + suffix, "Java Advanced", "Group integration module", 6, teacher.getId());
        MvcResult moduleResult = mockMvc.perform(post("/api/v1/semesters/{semesterId}/modules", semesterId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(moduleRequest)))
                .andExpect(status().isOk())
                .andReturn();
        UUID moduleId = UUID.fromString(objectMapper.readTree(
                moduleResult.getResponse().getContentAsString()).get("id").asText());

        for (User student : students) {
            mockMvc.perform(post("/api/v1/modules/{moduleId}/enrollments", moduleId)
                            .header("Authorization", bearer(teacherToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new EnrollStudentRequest(student.getId()))))
                    .andExpect(status().isOk());
        }
        return moduleId;
    }

    private User ensureUser(String email, String roleCode, String firstName, String lastName) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseGet(() -> {
                    User user = new User(
                            schoolId, email, passwordEncoder.encode(TEST_PASSWORD), firstName, lastName);
                    user.addRole(roleRepository.findByCode(roleCode).orElseThrow());
                    return userRepository.save(user);
                });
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
