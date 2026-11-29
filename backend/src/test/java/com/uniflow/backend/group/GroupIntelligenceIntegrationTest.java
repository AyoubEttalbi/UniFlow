package com.uniflow.backend.group;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.uniflow.backend.group.domain.ActivityLog;
import com.uniflow.backend.group.domain.ProjectGroup;
import com.uniflow.backend.group.domain.Task;
import com.uniflow.backend.group.infrastructure.ActivityLogRepository;
import com.uniflow.backend.group.infrastructure.ProjectGroupRepository;
import com.uniflow.backend.group.infrastructure.TaskRepository;
import com.uniflow.backend.identity.domain.User;
import com.uniflow.backend.identity.infrastructure.RoleRepository;
import com.uniflow.backend.identity.infrastructure.UserRepository;
import com.uniflow.shared.dto.ActivityRequest;
import com.uniflow.shared.dto.CreateAcademicYearRequest;
import com.uniflow.shared.dto.CreateModuleRequest;
import com.uniflow.shared.dto.CreateSemesterRequest;
import com.uniflow.shared.dto.EnrollStudentRequest;
import com.uniflow.shared.dto.GroupMemberResponse;
import com.uniflow.shared.dto.GroupRequest;
import com.uniflow.shared.dto.GroupResponse;
import com.uniflow.shared.dto.JoinGroupRequest;
import com.uniflow.shared.dto.LoginRequest;
import com.uniflow.shared.dto.MemberEvaluationRequest;
import com.uniflow.shared.dto.PeerReviewRequest;
import com.uniflow.shared.dto.ReviewRequest;
import com.uniflow.shared.dto.TaskRequest;
import com.uniflow.shared.dto.TaskResponse;
import com.uniflow.shared.dto.TokenResponse;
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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class GroupIntelligenceIntegrationTest {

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
    ProjectGroupRepository groupRepository;

    @Autowired
    TaskRepository taskRepository;

    @Autowired
    ActivityLogRepository activityLogRepository;

    @Autowired
    EntityManagerFactory entityManagerFactory;

    private UUID schoolId;
    private String adminToken;
    private User teacher;
    private String teacherToken;
    private String otherTeacherToken;
    private User studentA;
    private User studentB;
    private String studentAToken;
    private String studentBToken;

    @BeforeEach
    void setUp() throws Exception {
        adminToken = login("admin@uniflow.edu", "Admin1234!");
        schoolId = userRepository.findByEmailIgnoreCase("admin@uniflow.edu").orElseThrow().getSchoolId();
        teacher = ensureUser("intel.teacher@uniflow.edu", "TEACHER", "Intel", "Teacher");
        teacherToken = login(teacher.getEmail(), TEST_PASSWORD);
        User otherTeacher = ensureUser("intel.other@uniflow.edu", "TEACHER", "Other", "Teacher");
        otherTeacherToken = login(otherTeacher.getEmail(), TEST_PASSWORD);
        studentA = ensureUser("intel.a@uniflow.edu", "STUDENT", "Intel", "A");
        studentB = ensureUser("intel.b@uniflow.edu", "STUDENT", "Intel", "B");
        studentAToken = login(studentA.getEmail(), TEST_PASSWORD);
        studentBToken = login(studentB.getEmail(), TEST_PASSWORD);
    }

    @Test
    void intelligenceEndpointsExposeContributionHealthRiskAndPermissions() throws Exception {
        UUID moduleId = createStructure(List.of(studentA, studentB));
        UUID projectId = createPublishedProject(moduleId, "Intelligence project");
        GroupResponse group = createGroup(projectId, "Intelligence group", studentAToken);
        join(group.id(), group.inviteCode(), studentBToken);
        List<GroupMemberResponse> members = members(group.id(), studentAToken);
        UUID memberA = members.stream().filter(m -> m.studentId().equals(studentA.getId()))
                .findFirst().orElseThrow().id();
        UUID memberB = members.stream().filter(m -> m.studentId().equals(studentB.getId()))
                .findFirst().orElseThrow().id();

        TaskResponse first = createTask(group.id(), "API", memberA, null, "50",
                new BigDecimal("8"), 2, true);
        createTask(group.id(), "Blocking work", memberB, first.id(), "50",
                new BigDecimal("20"), 1, true);
        mockMvc.perform(post("/api/v1/groups/{groupId}/activate", group.id())
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk());

        submit(first.id(), studentAToken, "api.txt");
        var submissions = objectMapper.readTree(mockMvc.perform(
                        get("/api/v1/projects/{activityId}/submissions", projectId)
                                .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        UUID submissionId = UUID.fromString(submissions.get(0).get("submissionId").asText());
        mockMvc.perform(post("/api/v1/submissions/{submissionId}/review", submissionId)
                        .header("Authorization", bearer(teacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ReviewRequest("APPROVE", "Good", new BigDecimal("18"), new BigDecimal("20")))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/groups/{groupId}/peer-reviews", group.id())
                        .header("Authorization", bearer(studentBToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PeerReviewRequest(
                                memberA, first.id(), new BigDecimal("90"), "Solid work"))))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/groups/{groupId}/member-evaluations", group.id())
                        .header("Authorization", bearer(teacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MemberEvaluationRequest(
                                memberA, new BigDecimal("20"), new BigDecimal("20"), "Strong contributor"))))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/groups/{groupId}/member-evaluations", group.id())
                        .header("Authorization", bearer(teacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MemberEvaluationRequest(
                                memberB, new BigDecimal("10"), new BigDecimal("20"), "Needs more"))))
                .andExpect(status().isOk());

        activityLogRepository.save(new ActivityLog(schoolId, group.id(), studentA.getId(),
                "TEST_ACTIVITY", "TASK", null, null, Instant.now()));
        activityLogRepository.save(new ActivityLog(schoolId, group.id(), studentB.getId(),
                "TEST_ACTIVITY", "TASK", null, null, Instant.now()));

        String intelligenceJson = mockMvc.perform(get("/api/v1/groups/{groupId}/intelligence", group.id())
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contribution.members.length()").value(2))
                .andExpect(jsonPath("$.contribution.activeComponents.length()").value(4))
                .andExpect(jsonPath("$.health.severity").value("ALERT"))
                .andExpect(jsonPath("$.risk.status").value("BEHIND"))
                .andExpect(jsonPath("$.risk.daysLate").value(org.hamcrest.Matchers.greaterThanOrEqualTo(7)))
                .andReturn().getResponse().getContentAsString();
        JsonNode intelligence = objectMapper.readTree(intelligenceJson);
        assertThat(intelligence.path("health").path("flags").toString())
                .doesNotContain("INACTIVE_MEMBER");
        assertThat(intelligence.path("contribution").path("members").get(0)
                .path("teacherEvaluationShare").decimalValue()).isEqualByComparingTo("0.6667");
        assertThat(intelligence.path("contribution").path("members").get(0)
                .path("memberId").isMissingNode()).isTrue();

        mockMvc.perform(get("/api/v1/projects/{activityId}/heatmap", projectId)
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.milestones.length()").value(2))
                .andExpect(jsonPath("$.groups.length()").value(1))
                .andExpect(jsonPath("$.groups[0].healthSeverity").value("ALERT"))
                .andExpect(jsonPath("$.groups[0].riskStatus").value("BEHIND"))
                .andExpect(jsonPath("$.groups[0].cells[0].status").value("APPROVED"));

        mockMvc.perform(get("/api/v1/groups/{groupId}/intelligence", group.id())
                        .header("Authorization", bearer(studentBToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/projects/{activityId}/heatmap", projectId)
                        .header("Authorization", bearer(studentAToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/groups/{groupId}/intelligence", group.id())
                        .header("Authorization", bearer(otherTeacherToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/groups/{groupId}/member-evaluations", group.id())
                        .header("Authorization", bearer(studentAToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MemberEvaluationRequest(
                                memberA, BigDecimal.ONE, BigDecimal.valueOf(20), null))))
                .andExpect(status().isForbidden());
    }

    @Test
    void peerReviewsAreAnonymizedForStudents() throws Exception {
        UUID moduleId = createStructure(List.of(studentA, studentB));
        UUID projectId = createPublishedProject(moduleId, "Peer review project");
        GroupResponse group = createGroup(projectId, "Peer group", studentAToken);
        join(group.id(), group.inviteCode(), studentBToken);
        List<GroupMemberResponse> members = members(group.id(), studentAToken);
        UUID memberA = members.stream().filter(m -> m.studentId().equals(studentA.getId()))
                .findFirst().orElseThrow().id();
        UUID memberB = members.stream().filter(m -> m.studentId().equals(studentB.getId()))
                .findFirst().orElseThrow().id();
        TaskResponse task = createTask(group.id(), "Review task", memberA, null, "100",
                BigDecimal.ONE, 5, false);
        mockMvc.perform(post("/api/v1/groups/{groupId}/peer-reviews", group.id())
                        .header("Authorization", bearer(studentBToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PeerReviewRequest(
                                memberA, task.id(), new BigDecimal("75"), "Good"))))
                .andExpect(status().isOk());

        JsonNode studentView = objectMapper.readTree(mockMvc.perform(
                        get("/api/v1/groups/{groupId}/peer-reviews", group.id())
                                .header("Authorization", bearer(studentAToken)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(studentView.get(0).get("reviewerMemberId").isNull()).isTrue();
        assertThat(studentView.get(0).get("revieweeMemberId").isNull()).isTrue();
        assertThat(studentView.get(0).get("reviewerLabel").asText()).isEqualTo("Member B");
        assertThat(studentView.get(0).get("revieweeLabel").asText()).isEqualTo("Member A");

        JsonNode teacherView = objectMapper.readTree(mockMvc.perform(
                        get("/api/v1/groups/{groupId}/peer-reviews", group.id())
                                .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(teacherView.get(0).get("reviewerMemberId").asText()).isEqualTo(memberB.toString());
        assertThat(teacherView.get(0).get("revieweeMemberId").asText()).isEqualTo(memberA.toString());
    }

    @Test
    void heatmapQueryCountIsBoundedForEightGroupsAndSixMilestones() throws Exception {
        UUID moduleId = createStructure(List.of(studentA));
        UUID projectId = createPublishedProject(moduleId, "Heatmap project");
        Instant due = Instant.now().plus(5, ChronoUnit.DAYS);
        List<String> milestones = List.of("M1", "M2", "M3", "M4", "M5", "M6");
        for (int index = 0; index < 8; index++) {
            ProjectGroup group = groupRepository.save(new ProjectGroup(
                    schoolId, projectId, "Heatmap group " + index, "HM" + index + UUID.randomUUID().toString().substring(0, 6),
                    null, teacher.getId()));
            for (String milestone : milestones) {
                taskRepository.save(new Task(group.getId(), milestone, null, BigDecimal.ONE,
                        BigDecimal.ONE, due, true, null, teacher.getId()));
            }
        }

        mockMvc.perform(get("/api/v1/projects/{activityId}/heatmap", projectId)
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.groups.length()").value(8))
                .andExpect(jsonPath("$.milestones.length()").value(6));

        SessionFactory sessionFactory = entityManagerFactory.unwrap(SessionFactory.class);
        Statistics statistics = sessionFactory.getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        try {
            mockMvc.perform(get("/api/v1/projects/{activityId}/heatmap", projectId)
                            .header("Authorization", bearer(teacherToken)))
                    .andExpect(status().isOk());
            assertThat(statistics.getPrepareStatementCount()).isBetween(1L, 15L);
        } finally {
            statistics.setStatisticsEnabled(false);
            statistics.clear();
        }
    }

    private List<GroupMemberResponse> members(UUID groupId, String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/groups/{groupId}/members", groupId)
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andReturn();
        return objectMapper.readValue(result.getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, GroupMemberResponse.class));
    }

    private GroupResponse createGroup(UUID projectId, String name, String token) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/projects/{activityId}/groups", projectId)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new GroupRequest(name, null))))
                .andExpect(status().isOk()).andReturn();
        return objectMapper.readValue(result.getResponse().getContentAsString(), GroupResponse.class);
    }

    private void join(UUID groupId, String code, String token) throws Exception {
        mockMvc.perform(post("/api/v1/groups/{groupId}/join", groupId)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new JoinGroupRequest(code))))
                .andExpect(status().isOk());
    }

    private TaskResponse createTask(UUID groupId, String title, UUID assignee, UUID blockedBy,
                                    String weight, BigDecimal hours, int dueInDays, boolean milestone)
            throws Exception {
        TaskRequest request = new TaskRequest(title, "M5 task", assignee, "PENDING", 0,
                new BigDecimal(weight), hours, Instant.now().plus(dueInDays, ChronoUnit.DAYS),
                milestone, blockedBy, null);
        MvcResult result = mockMvc.perform(post("/api/v1/groups/{groupId}/tasks", groupId)
                        .header("Authorization", bearer(teacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk()).andReturn();
        return objectMapper.readValue(result.getResponse().getContentAsString(), TaskResponse.class);
    }

    private void submit(UUID taskId, String token, String fileName) throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", fileName, "text/plain",
                ("content of " + fileName).getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/v1/tasks/{taskId}/submissions", taskId)
                        .file(file).param("notes", "M5")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk());
    }

    private UUID createPublishedProject(UUID moduleId, String title) throws Exception {
        ActivityRequest request = new ActivityRequest("PROJECT", title, "Build it", null,
                Instant.now().plus(10, ChronoUnit.DAYS), BigDecimal.valueOf(12), BigDecimal.valueOf(40),
                null, true, 5);
        MvcResult created = mockMvc.perform(post("/api/v1/modules/{moduleId}/activities", moduleId)
                        .header("Authorization", bearer(teacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk()).andReturn();
        UUID activityId = UUID.fromString(objectMapper.readTree(
                created.getResponse().getContentAsString()).get("id").asText());
        mockMvc.perform(post("/api/v1/activities/{activityId}/publish", activityId)
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk());
        return activityId;
    }

    private UUID createStructure(List<User> students) throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        MvcResult yearResult = mockMvc.perform(post("/api/v1/academic-years")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateAcademicYearRequest(
                                "AY-" + suffix, LocalDate.now().minusMonths(2), LocalDate.now().plusMonths(8), true))))
                .andExpect(status().isOk()).andReturn();
        UUID yearId = UUID.fromString(objectMapper.readTree(
                yearResult.getResponse().getContentAsString()).get("id").asText());

        MvcResult semesterResult = mockMvc.perform(post("/api/v1/academic-years/{yearId}/semesters", yearId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateSemesterRequest(
                                1, LocalDate.now().minusMonths(1), LocalDate.now().plusMonths(5), true))))
                .andExpect(status().isOk()).andReturn();
        UUID semesterId = UUID.fromString(objectMapper.readTree(
                semesterResult.getResponse().getContentAsString()).get("id").asText());

        MvcResult moduleResult = mockMvc.perform(post("/api/v1/semesters/{semesterId}/modules", semesterId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateModuleRequest(
                                "MOD-" + suffix, "Intelligence module", "M5 tests", 6, teacher.getId()))))
                .andExpect(status().isOk()).andReturn();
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
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            User user = new User(schoolId, email, passwordEncoder.encode(TEST_PASSWORD), firstName, lastName);
            user.addRole(roleRepository.findByCode(roleCode).orElseThrow());
            return userRepository.save(user);
        });
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, password))))
                .andExpect(status().isOk()).andReturn();
        return objectMapper.readValue(result.getResponse().getContentAsString(), TokenResponse.class).accessToken();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
