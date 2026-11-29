package com.uniflow.backend.exam;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.uniflow.backend.exam.infrastructure.ConceptMasteryRepository;
import com.uniflow.backend.exam.infrastructure.QuestionRepository;
import com.uniflow.backend.exam.infrastructure.ReviewCardRepository;
import com.uniflow.backend.academic.domain.School;
import com.uniflow.backend.academic.infrastructure.SchoolRepository;
import com.uniflow.backend.identity.domain.User;
import com.uniflow.backend.identity.infrastructure.RoleRepository;
import com.uniflow.backend.identity.infrastructure.UserRepository;
import com.uniflow.backend.resource.infrastructure.MaterialChunkRepository;
import com.uniflow.backend.resource.infrastructure.MaterialVersionRepository;
import com.uniflow.shared.dto.AnswerRequest;
import com.uniflow.shared.dto.AttemptResponse;
import com.uniflow.shared.dto.CreateAcademicYearRequest;
import com.uniflow.shared.dto.CreateModuleRequest;
import com.uniflow.shared.dto.CreateSemesterRequest;
import com.uniflow.shared.dto.EnrollStudentRequest;
import com.uniflow.shared.dto.GroundedAnswerRequest;
import com.uniflow.shared.dto.LoginRequest;
import com.uniflow.shared.dto.QuizRequest;
import com.uniflow.shared.dto.TokenResponse;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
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

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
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
@TestPropertySource(properties = "app.storage.location=target/test-uploads-m6")
class ExamCoachIntegrationTest {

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
    SchoolRepository schoolRepository;

    @Autowired
    RoleRepository roleRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    MaterialVersionRepository versionRepository;

    @Autowired
    MaterialChunkRepository chunkRepository;

    @Autowired
    QuestionRepository questionRepository;

    @Autowired
    ConceptMasteryRepository masteryRepository;

    @Autowired
    ReviewCardRepository reviewCardRepository;

    private UUID schoolId;
    private String adminToken;
    private User teacher;
    private String teacherToken;
    private String otherTeacherToken;
    private User student;
    private String studentToken;
    private User studentB;
    private String studentBToken;
    private String otherSchoolAdminToken;

    @BeforeEach
    void setUp() throws Exception {
        adminToken = login("admin@uniflow.edu", "Admin1234!");
        schoolId = userRepository.findByEmailIgnoreCase("admin@uniflow.edu").orElseThrow().getSchoolId();
        teacher = ensureUser("exam.teacher@uniflow.edu", "TEACHER", "Exam", "Teacher");
        teacherToken = login(teacher.getEmail(), TEST_PASSWORD);
        User otherTeacher = ensureUser("exam.other@uniflow.edu", "TEACHER", "Other", "Teacher");
        otherTeacherToken = login(otherTeacher.getEmail(), TEST_PASSWORD);
        student = ensureUser("exam.student@uniflow.edu", "STUDENT", "Exam", "Student");
        studentToken = login(student.getEmail(), TEST_PASSWORD);
        studentB = ensureUser("exam.student.b@uniflow.edu", "STUDENT", "Exam", "StudentB");
        studentBToken = login(studentB.getEmail(), TEST_PASSWORD);
        otherSchoolAdminToken = createOtherSchoolAdmin();
    }

    @Test
    void pdfIngestionQuizAttemptMasteryReviewReadinessAndGroundedAnswerWork() throws Exception {
        UUID moduleId = createStructure();
        MockMultipartFile pdf = pdfFile();
        MvcResult uploaded = mockMvc.perform(multipart("/api/v1/modules/{moduleId}/materials", moduleId)
                        .file(pdf)
                        .param("title", "Java course notes")
                        .param("type", "COURSE_PDF")
                        .param("visibility", "OFFICIAL")
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentVersionNo").value(1))
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andReturn();
        UUID materialId = UUID.fromString(objectMapper.readTree(
                uploaded.getResponse().getContentAsString()).get("id").asText());
        UUID versionId = versionRepository.findFirstByMaterialIdOrderByVersionNoDesc(materialId)
                .orElseThrow().getId();
        var chunks = chunkRepository.findAllByMaterialVersionIdOrderByOrdinalAsc(versionId);
        assertThat(chunks).hasSizeGreaterThan(1);
        assertThat(chunks.stream().map(chunk -> chunk.getPageNumber()).distinct()).containsExactly(1, 2);
        assertThat(chunks.stream().filter(chunk -> chunk.getPageNumber() == 1)
                .allMatch(chunk -> chunk.getContent().contains("Multithreading"))).isTrue();
        assertThat(chunks.stream().filter(chunk -> chunk.getPageNumber() == 2)
                .allMatch(chunk -> chunk.getContent().contains("indexing"))).isTrue();

        mockMvc.perform(get("/api/v1/modules/{moduleId}/materials", moduleId)
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/api/v1/materials/{materialId}/versions", materialId)
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        MvcResult quizResult = mockMvc.perform(post("/api/v1/material-versions/{versionId}/quizzes", versionId)
                        .header("Authorization", bearer(teacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new QuizRequest("Java quiz", "MEDIUM", 8))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questionCount").value(8))
                .andReturn();
        UUID quizId = UUID.fromString(objectMapper.readTree(
                quizResult.getResponse().getContentAsString()).get("id").asText());

        MvcResult attemptResult = mockMvc.perform(post("/api/v1/quizzes/{quizId}/attempts", quizId)
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andReturn();
        AttemptResponse attempt = objectMapper.readValue(
                attemptResult.getResponse().getContentAsString(), AttemptResponse.class);
        assertThat(attempt.questions()).hasSize(8);

        mockMvc.perform(post("/api/v1/attempts/{attemptId}/answers", attempt.id())
                        .header("Authorization", bearer(studentBToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[]"))
                .andExpect(status().isNotFound());

        List<AnswerRequest> answers = new ArrayList<>();
        var questions = questionRepository.findAllByQuizIdOrderByPositionAsc(quizId);
        for (int i = 0; i < questions.size(); i++) {
            String correct = objectMapper.readValue(questions.get(i).getCorrectAnswer(), String.class);
            String response = i % 2 == 0 ? correct : "wrong answer";
            answers.add(new AnswerRequest(questions.get(i).getId(), response));
        }
        JsonNode attemptResultJson = objectMapper.readTree(mockMvc.perform(
                        post("/api/v1/attempts/{attemptId}/answers", attempt.id())
                                .header("Authorization", bearer(studentToken))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(answers)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answers.length()").value(8))
                .andReturn().getResponse().getContentAsString());
        assertThat(attemptResultJson.get("score").decimalValue()).isGreaterThan(BigDecimal.ZERO);

        assertThat(masteryRepository.findAllByStudentIdAndModuleIdOrderByMasteryAsc(student.getId(), moduleId))
                .isNotEmpty();
        var cards = reviewCardRepository.findAllByStudentIdAndModuleId(student.getId(), moduleId);
        assertThat(cards).hasSize(8);
        UUID cardId = cards.get(0).getId();
        mockMvc.perform(post("/api/v1/review-cards/{cardId}/review", cardId)
                        .header("Authorization", bearer(studentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quality\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.intervalDays").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));

        JsonNode readinessJson = objectMapper.readTree(mockMvc.perform(
                        get("/api/v1/modules/{moduleId}/readiness", moduleId)
                                .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estimate").value(true))
                .andReturn().getResponse().getContentAsString());
        assertThat(readinessJson.get("score").decimalValue()).isGreaterThan(BigDecimal.ZERO);
        mockMvc.perform(get("/api/v1/modules/{moduleId}/weak-topics", moduleId)
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
        mockMvc.perform(get("/api/v1/modules/{moduleId}/quiz-attempts", moduleId)
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        JsonNode grounded = objectMapper.readTree(mockMvc.perform(
                        post("/api/v1/material-versions/{versionId}/ask", versionId)
                                .header("Authorization", bearer(studentToken))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(
                                        new GroundedAnswerRequest("multithreading deadlocks"))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(grounded.get("supported").asBoolean()).isTrue();
        assertThat(grounded.get("citedPages").size()).isGreaterThan(0);
        assertThat(grounded.get("answer").asText()).contains("(p.");

        mockMvc.perform(post("/api/v1/material-versions/{versionId}/ask", versionId)
                        .header("Authorization", bearer(studentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new GroundedAnswerRequest("quantum cryptography"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.supported").value(false));
    }

    @Test
    void permissionsAreEnforcedForMaterialsQuizzesAndAssistant() throws Exception {
        UUID moduleId = createStructure();
        MockMultipartFile pdf = pdfFile();

        mockMvc.perform(multipart("/api/v1/modules/{moduleId}/materials", moduleId)
                        .file(pdf).param("title", "Nope")
                        .header("Authorization", bearer(otherTeacherToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(multipart("/api/v1/modules/{moduleId}/materials", moduleId)
                        .file(pdf).param("title", "Nope")
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(multipart("/api/v1/modules/{moduleId}/materials", moduleId)
                        .file(pdf).param("title", "Nope")
                        .header("Authorization", bearer(otherSchoolAdminToken)))
                .andExpect(status().isNotFound());

        mockMvc.perform(multipart("/api/v1/modules/{moduleId}/materials", moduleId)
                        .file(pdf).param("title", "Allowed")
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk());
        UUID versionId = versionRepository.findAll().stream()
                .filter(version -> version.getFileName().equals("notes.pdf"))
                .findFirst().orElseThrow().getId();

        mockMvc.perform(post("/api/v1/material-versions/{versionId}/quizzes", versionId)
                        .header("Authorization", bearer(otherTeacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new QuizRequest("Nope", "MEDIUM", 4))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/modules/{moduleId}/quizzes", moduleId)
                        .header("Authorization", bearer(otherTeacherToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/material-versions/{versionId}/ask", versionId)
                        .header("Authorization", bearer(otherTeacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new GroundedAnswerRequest("threads"))))
                .andExpect(status().isForbidden());
    }

    private MockMultipartFile pdfFile() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (PDDocument document = new PDDocument()) {
            for (int page = 1; page <= 2; page++) {
                PDPage pdPage = new PDPage();
                document.addPage(pdPage);
                try (PDPageContentStream stream = new PDPageContentStream(document, pdPage)) {
                    stream.beginText();
                    stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11);
                    stream.newLineAtOffset(40, 760);
                    String[] lines = page == 1 ? new String[]{
                            "Multithreading executes threads concurrently and improves throughput.",
                            "Deadlocks block threads permanently when locks are badly ordered.",
                            "Threads and synchronization are core concepts of this course.",
                            "Revision of concurrency is required for the exam."
                    } : new String[]{
                            "Database indexing accelerates queries on large tables.",
                            "Indexing consumes additional storage and slows writes.",
                            "Query planning and indexes are core database concepts.",
                            "Revision of indexing is required for the exam."
                    };
                    for (String line : lines) {
                        stream.showText(line);
                        stream.newLineAtOffset(0, -16);
                    }
                    stream.endText();
                }
            }
            document.save(out);
        }
        return new MockMultipartFile("file", "notes.pdf", "application/pdf", out.toByteArray());
    }

    private String createOtherSchoolAdmin() throws Exception {
        School school = schoolRepository.save(new School(
                "OTHER-" + UUID.randomUUID().toString().substring(0, 8), "Other School", "UTC"));
        User admin = new User(school.getId(),
                "other-exam-admin-" + UUID.randomUUID().toString().substring(0, 8) + "@uniflow.edu",
                passwordEncoder.encode(TEST_PASSWORD), "Other", "Admin");
        admin.addRole(roleRepository.findByCode("ADMIN").orElseThrow());
        User saved = userRepository.save(admin);
        return login(saved.getEmail(), TEST_PASSWORD);
    }

    private UUID createStructure() throws Exception {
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
                                "MOD-" + suffix, "Exam module", "M6 tests", 6, teacher.getId()))))
                .andExpect(status().isOk()).andReturn();
        UUID moduleId = UUID.fromString(objectMapper.readTree(
                moduleResult.getResponse().getContentAsString()).get("id").asText());

        for (User enrolled : List.of(student, studentB)) {
            mockMvc.perform(post("/api/v1/modules/{moduleId}/enrollments", moduleId)
                            .header("Authorization", bearer(teacherToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new EnrollStudentRequest(enrolled.getId()))))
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
