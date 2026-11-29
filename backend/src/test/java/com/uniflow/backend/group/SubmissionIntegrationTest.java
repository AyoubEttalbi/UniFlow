package com.uniflow.backend.group;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.uniflow.backend.identity.domain.User;
import com.uniflow.backend.identity.infrastructure.RoleRepository;
import com.uniflow.backend.identity.infrastructure.UserRepository;
import com.uniflow.shared.dto.AnnouncementRequest;
import com.uniflow.shared.dto.CreateAcademicYearRequest;
import com.uniflow.shared.dto.CreateModuleRequest;
import com.uniflow.shared.dto.CreateSemesterRequest;
import com.uniflow.shared.dto.EnrollStudentRequest;
import com.uniflow.shared.dto.GradeRequest;
import com.uniflow.shared.dto.GroupMemberResponse;
import com.uniflow.shared.dto.GroupRequest;
import com.uniflow.shared.dto.GroupResponse;
import com.uniflow.shared.dto.JoinGroupRequest;
import com.uniflow.shared.dto.LoginRequest;
import com.uniflow.shared.dto.PeerReviewRequest;
import com.uniflow.shared.dto.ReviewRequest;
import com.uniflow.shared.dto.SubmissionResponse;
import com.uniflow.shared.dto.SubmissionVersionResponse;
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
class SubmissionIntegrationTest {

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
    private String otherTeacherToken;
    private User studentA;
    private User studentB;
    private String studentAToken;
    private String studentBToken;

    @BeforeEach
    void setUp() throws Exception {
        adminToken = login("admin@uniflow.edu", "Admin1234!");
        schoolId = userRepository.findByEmailIgnoreCase("admin@uniflow.edu").orElseThrow().getSchoolId();
        teacher = ensureUser("review.teacher@uniflow.edu", "TEACHER", "Review", "Teacher");
        teacherToken = login(teacher.getEmail(), TEST_PASSWORD);
        User otherTeacher = ensureUser("review.other@uniflow.edu", "TEACHER", "Other", "Teacher");
        otherTeacherToken = login(otherTeacher.getEmail(), TEST_PASSWORD);
        studentA = ensureUser("review.a@uniflow.edu", "STUDENT", "Review", "A");
        studentB = ensureUser("review.b@uniflow.edu", "STUDENT", "Review", "B");
        studentAToken = login(studentA.getEmail(), TEST_PASSWORD);
        studentBToken = login(studentB.getEmail(), TEST_PASSWORD);
    }

    @Test
    void submissionLifecycleVersionsTransitionsAndFeedbackHistory() throws Exception {
        UUID moduleId = createStructure(List.of(studentA, studentB));
        UUID projectId = createPublishedProject(moduleId);
        GroupResponse group = createGroup(projectId, "Review group", studentAToken);
        join(group.id(), group.inviteCode(), studentBToken);
        TaskResponse task = createTask(group.id());
        mockMvc.perform(post("/api/v1/groups/{groupId}/activate", group.id())
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk());

        SubmissionResponse first = submit(task.id(), studentAToken, "first.txt", "initial");
        assertThat(first.status()).isEqualTo("SUBMITTED");
        assertThat(first.currentVersionNo()).isEqualTo(1);

        review(first.id(), "UNDER_REVIEW", null, null, teacherToken);
        review(first.id(), "REQUEST_CHANGES", "Please fix chapter 2", null, teacherToken);

        mockMvc.perform(post("/api/v1/submissions/{submissionId}/review", first.id())
                        .header("Authorization", bearer(teacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ReviewRequest("APPROVE", "too early", null, null))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));

        SubmissionResponse second = submit(task.id(), studentAToken, "second.txt", "corrected");
        assertThat(second.currentVersionNo()).isEqualTo(2);
        assertThat(second.status()).isEqualTo("RESUBMITTED");

        mockMvc.perform(post("/api/v1/submissions/{submissionId}/review", first.id())
                        .header("Authorization", bearer(teacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ReviewRequest("APPROVE", "Well done", new BigDecimal("18"), new BigDecimal("20")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(get("/api/v1/groups/{groupId}/progress", group.id())
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvedProgress").value(1.0));

        mockMvc.perform(post("/api/v1/submissions/{submissionId}/review", first.id())
                        .header("Authorization", bearer(teacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ReviewRequest("UNDER_REVIEW", null, null, null))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));

        MvcResult versionsResult = mockMvc.perform(get("/api/v1/submissions/{submissionId}/versions", first.id())
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk())
                .andReturn();
        List<SubmissionVersionResponse> versions = objectMapper.readValue(
                versionsResult.getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, SubmissionVersionResponse.class));
        assertThat(versions).extracting(SubmissionVersionResponse::versionNo).containsExactly(2, 1);
        assertThat(versions).extracting(SubmissionVersionResponse::fileName).contains("first.txt", "second.txt");

        MvcResult download = mockMvc.perform(get("/api/v1/submissions/{submissionId}/versions/1/download", first.id())
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(download.getResponse().getContentAsByteArray())
                .isEqualTo("content of first.txt".getBytes(StandardCharsets.UTF_8));

        MvcResult historyResult = mockMvc.perform(get("/api/v1/submissions/{submissionId}/history", first.id())
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk())
                .andReturn();
        com.fasterxml.jackson.databind.JsonNode historyNode =
                objectMapper.readTree(historyResult.getResponse().getContentAsString());
        List<String> feedbackList = new java.util.ArrayList<>();
        for (com.fasterxml.jackson.databind.JsonNode node : historyNode) {
            String value = node.path("feedback").asText();
            if (!value.isBlank()) {
                feedbackList.add(value);
            }
        }
        assertThat(feedbackList).containsExactly("Please fix chapter 2", "Well done");
    }

    @Test
    void otherTeacherCannotReviewAndStudentsCannotReview() throws Exception {
        UUID moduleId = createStructure(List.of(studentA));
        UUID projectId = createPublishedProject(moduleId);
        GroupResponse group = createGroup(projectId, "Ownership group", studentAToken);
        TaskResponse task = createTask(group.id());
        SubmissionResponse submission = submit(task.id(), studentAToken, "work.txt", null);

        mockMvc.perform(post("/api/v1/submissions/{submissionId}/review", submission.id())
                        .header("Authorization", bearer(otherTeacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ReviewRequest("APPROVE", null, null, null))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/submissions/{submissionId}/review", submission.id())
                        .header("Authorization", bearer(studentAToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ReviewRequest("APPROVE", null, null, null))))
                .andExpect(status().isForbidden());
    }

    @Test
    void teacherWorkspaceOverviewRankingAndInactiveReport() throws Exception {
        UUID moduleId = createStructure(List.of(studentA, studentB));
        UUID projectId = createPublishedProject(moduleId);
        createGroup(projectId, "Workspace group", studentAToken);
        createTask(group(projectId).id(), 1);

        mockMvc.perform(get("/api/v1/projects/{activityId}/class-overview", projectId)
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.groups.length()").value(1))
                .andExpect(jsonPath("$.ranking.length()").value(1));

        mockMvc.perform(get("/api/v1/projects/{activityId}/at-risk", projectId)
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].atRisk").value(true));

        mockMvc.perform(get("/api/v1/projects/{activityId}/submissions", projectId)
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(get("/api/v1/projects/{activityId}/inactive", projectId)
                        .param("days", "7")
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(get("/api/v1/projects/{activityId}/class-overview", projectId)
                        .header("Authorization", bearer(studentAToken)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/projects/{activityId}/submissions", projectId)
                        .header("Authorization", bearer(otherTeacherToken)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/modules/{moduleId}/announcements", moduleId)
                        .header("Authorization", bearer(otherTeacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AnnouncementRequest("Nope", "Nope"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/modules/{moduleId}/grades", moduleId)
                        .header("Authorization", bearer(otherTeacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new GradeRequest(
                                studentA.getId(), null, BigDecimal.ONE, BigDecimal.valueOf(20), "TEACHER", true))))
                .andExpect(status().isForbidden());
    }

    @Test
    void announcementGradesAndPeerReviewsWork() throws Exception {
        UUID moduleId = createStructure(List.of(studentA, studentB));
        UUID projectId = createPublishedProject(moduleId);
        GroupResponse group = createGroup(projectId, "Evaluation group", studentAToken);
        join(group.id(), group.inviteCode(), studentBToken);

        mockMvc.perform(post("/api/v1/modules/{moduleId}/announcements", moduleId)
                        .header("Authorization", bearer(teacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AnnouncementRequest("Sprint review", "Friday at 10"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/notifications")
                        .header("Authorization", bearer(studentAToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].type").value("ANNOUNCEMENT"));

        mockMvc.perform(post("/api/v1/modules/{moduleId}/grades", moduleId)
                        .header("Authorization", bearer(teacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new GradeRequest(
                                studentA.getId(), null, new BigDecimal("17"), new BigDecimal("20"), "TEACHER", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(17));

        MvcResult memberResult = mockMvc.perform(get("/api/v1/groups/{groupId}/members", group.id())
                        .header("Authorization", bearer(studentAToken)))
                .andReturn();
        List<GroupMemberResponse> members = objectMapper.readValue(
                memberResult.getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, GroupMemberResponse.class));
        UUID reviewer = members.stream().filter(m -> m.studentId().equals(studentA.getId()))
                .findFirst().orElseThrow().id();
        UUID reviewee = members.stream().filter(m -> m.studentId().equals(studentB.getId()))
                .findFirst().orElseThrow().id();

        mockMvc.perform(post("/api/v1/groups/{groupId}/peer-reviews", group.id())
                        .header("Authorization", bearer(studentAToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PeerReviewRequest(
                                reviewee, null, new BigDecimal("80"), "Solid work"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewerMemberId").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.reviewerLabel").value("Member A"));
    }

    private GroupResponse group(UUID projectId) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/projects/{activityId}/groups", projectId)
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk())
                .andReturn();
        List<GroupResponse> groups = objectMapper.readValue(
                result.getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, GroupResponse.class));
        assertThat(groups).isNotEmpty();
        return groups.get(0);
    }

    private SubmissionResponse submit(UUID taskId, String token, String fileName, String notes) throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", fileName, "text/plain", ("content of " + fileName).getBytes(StandardCharsets.UTF_8));
        MvcResult result = mockMvc.perform(multipart("/api/v1/tasks/{taskId}/submissions", taskId)
                        .file(file)
                        .param("notes", notes == null ? "" : notes)
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readValue(result.getResponse().getContentAsString(), SubmissionResponse.class);
    }

    private void review(UUID submissionId, String decision, String feedback, BigDecimal score, String token)
            throws Exception {
        mockMvc.perform(post("/api/v1/submissions/{submissionId}/review", submissionId)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ReviewRequest(decision, feedback, score, null))))
                .andExpect(status().isOk());
    }

    private GroupResponse createGroup(UUID projectId, String name, String token) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/projects/{activityId}/groups", projectId)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new GroupRequest(name, null))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readValue(result.getResponse().getContentAsString(), GroupResponse.class);
    }

    private void join(UUID groupId, String code, String token) throws Exception {
        mockMvc.perform(post("/api/v1/groups/{groupId}/join", groupId)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new JoinGroupRequest(code))))
                .andExpect(status().isOk());
    }

    private TaskResponse createTask(UUID groupId) throws Exception {
        return createTask(groupId, 10);
    }

    private TaskResponse createTask(UUID groupId, int dueInDays) throws Exception {
        TaskRequest request = new TaskRequest(
                "Backend", "Implement API", null, "PENDING", 0, BigDecimal.valueOf(100),
                BigDecimal.ONE, Instant.now().plus(dueInDays, ChronoUnit.DAYS), false, null, null);
        MvcResult result = mockMvc.perform(post("/api/v1/groups/{groupId}/tasks", groupId)
                        .header("Authorization", bearer(teacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readValue(result.getResponse().getContentAsString(), TaskResponse.class);
    }

    private UUID createPublishedProject(UUID moduleId) throws Exception {
        var request = new com.uniflow.shared.dto.ActivityRequest(
                "PROJECT", "Java project", "Build it", null,
                Instant.now().plus(10, ChronoUnit.DAYS), BigDecimal.valueOf(12), BigDecimal.valueOf(40),
                null, true, 5);
        MvcResult created = mockMvc.perform(post("/api/v1/modules/{moduleId}/activities", moduleId)
                        .header("Authorization", bearer(teacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();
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
                .andExpect(status().isOk())
                .andReturn();
        UUID yearId = UUID.fromString(objectMapper.readTree(
                yearResult.getResponse().getContentAsString()).get("id").asText());

        MvcResult semesterResult = mockMvc.perform(post("/api/v1/academic-years/{yearId}/semesters", yearId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateSemesterRequest(
                                1, LocalDate.now().minusMonths(1), LocalDate.now().plusMonths(5), true))))
                .andExpect(status().isOk())
                .andReturn();
        UUID semesterId = UUID.fromString(objectMapper.readTree(
                semesterResult.getResponse().getContentAsString()).get("id").asText());

        MvcResult moduleResult = mockMvc.perform(post("/api/v1/semesters/{semesterId}/modules", semesterId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateModuleRequest(
                                "MOD-" + suffix, "Review module", "M4 tests", 6, teacher.getId()))))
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
