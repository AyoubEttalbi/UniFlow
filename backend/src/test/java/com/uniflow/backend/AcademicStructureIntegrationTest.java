package com.uniflow.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.uniflow.backend.academic.domain.School;
import com.uniflow.backend.academic.infrastructure.SchoolRepository;
import com.uniflow.backend.identity.domain.Role;
import com.uniflow.backend.identity.domain.User;
import com.uniflow.backend.identity.infrastructure.RoleRepository;
import com.uniflow.backend.identity.infrastructure.UserRepository;
import com.uniflow.shared.dto.AcademicYearResponse;
import com.uniflow.shared.dto.CreateAcademicYearRequest;
import com.uniflow.shared.dto.CreateModuleRequest;
import com.uniflow.shared.dto.CreateSemesterRequest;
import com.uniflow.shared.dto.EnrollStudentRequest;
import com.uniflow.shared.dto.EnrollmentResponse;
import com.uniflow.shared.dto.LoginRequest;
import com.uniflow.shared.dto.ModuleResponse;
import com.uniflow.shared.dto.SemesterResponse;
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

import java.time.LocalDate;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class AcademicStructureIntegrationTest {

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

    private String adminToken;
    private User teacherUser;
    private String teacherToken;
    private User otherTeacherUser;
    private String otherTeacherToken;
    private User studentUser;
    private String studentToken;

    @BeforeEach
    void setupUsers() throws Exception {
        // 1. Login admin
        MvcResult adminLogin = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("admin@uniflow.edu", "Admin1234!"))))
                .andExpect(status().isOk())
                .andReturn();
        this.adminToken = objectMapper.readValue(adminLogin.getResponse().getContentAsString(), TokenResponse.class).accessToken();

        User admin = userRepository.findByEmailIgnoreCase("admin@uniflow.edu").orElseThrow();
        UUID schoolId = admin.getSchoolId();

        Role teacherRole = roleRepository.findByCode("TEACHER").orElseThrow();
        Role studentRole = roleRepository.findByCode("STUDENT").orElseThrow();

        // 2. Create primary teacher
        if (teacherUser == null) {
            teacherUser = userRepository.findByEmailIgnoreCase("prof.smith@uniflow.edu")
                    .orElseGet(() -> {
                        User t = new User(schoolId, "prof.smith@uniflow.edu", passwordEncoder.encode("Teacher1234!"), "Alan", "Smith");
                        t.addRole(teacherRole);
                        return userRepository.save(t);
                    });
        }

        // 3. Create second teacher (for ownership verification)
        if (otherTeacherUser == null) {
            otherTeacherUser = userRepository.findByEmailIgnoreCase("prof.jones@uniflow.edu")
                    .orElseGet(() -> {
                        User t = new User(schoolId, "prof.jones@uniflow.edu", passwordEncoder.encode("Teacher1234!"), "Bob", "Jones");
                        t.addRole(teacherRole);
                        return userRepository.save(t);
                    });
        }

        // 4. Create student
        if (studentUser == null) {
            studentUser = userRepository.findByEmailIgnoreCase("alice.student@uniflow.edu")
                    .orElseGet(() -> {
                        User s = new User(schoolId, "alice.student@uniflow.edu", passwordEncoder.encode("Student1234!"), "Alice", "Johnson");
                        s.addRole(studentRole);
                        return userRepository.save(s);
                    });
        }

        MvcResult teacherLogin = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("prof.smith@uniflow.edu", "Teacher1234!"))))
                .andExpect(status().isOk())
                .andReturn();
        this.teacherToken = objectMapper.readValue(teacherLogin.getResponse().getContentAsString(), TokenResponse.class).accessToken();

        MvcResult otherTeacherLogin = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("prof.jones@uniflow.edu", "Teacher1234!"))))
                .andExpect(status().isOk())
                .andReturn();
        this.otherTeacherToken = objectMapper.readValue(otherTeacherLogin.getResponse().getContentAsString(), TokenResponse.class).accessToken();

        MvcResult studentLogin = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("alice.student@uniflow.edu", "Student1234!"))))
                .andExpect(status().isOk())
                .andReturn();
        this.studentToken = objectMapper.readValue(studentLogin.getResponse().getContentAsString(), TokenResponse.class).accessToken();
    }

    @Test
    void studentCannotCreateAcademicYear() throws Exception {
        CreateAcademicYearRequest request = new CreateAcademicYearRequest(
                "2026-2027",
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2027, 6, 30),
                true
        );

        mockMvc.perform(post("/api/v1/academic-years")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }

    @Test
    void validationErrorsOnInvalidAcademicYearDates() throws Exception {
        CreateAcademicYearRequest request = new CreateAcademicYearRequest(
                "2026-2027",
                LocalDate.of(2027, 6, 30),
                LocalDate.of(2026, 9, 1),
                true
        );

        mockMvc.perform(post("/api/v1/academic-years")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_DATES"));
    }

    @Test
    void fullAcademicWorkflowYearSemesterModuleEnrollment() throws Exception {
        // 1. Admin creates Academic Year
        String yearLabel = "AY-" + UUID.randomUUID().toString().substring(0, 8);
        CreateAcademicYearRequest yearReq = new CreateAcademicYearRequest(
                yearLabel,
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2027, 6, 30),
                true
        );

        MvcResult yearResult = mockMvc.perform(post("/api/v1/academic-years")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(yearReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.label").value(yearLabel))
                .andReturn();

        AcademicYearResponse year = objectMapper.readValue(
                yearResult.getResponse().getContentAsString(), AcademicYearResponse.class);

        // 2. Admin creates Semester
        CreateSemesterRequest semReq = new CreateSemesterRequest(
                1,
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2027, 1, 31),
                true
        );

        MvcResult semResult = mockMvc.perform(post("/api/v1/academic-years/" + year.id() + "/semesters")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(semReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value(1))
                .andReturn();

        SemesterResponse semester = objectMapper.readValue(
                semResult.getResponse().getContentAsString(), SemesterResponse.class);

        // 3. Teacher creates a Module for themselves
        CreateModuleRequest modReq = new CreateModuleRequest(
                "JAVA-ADV-" + UUID.randomUUID().toString().substring(0, 4),
                "Java Advanced",
                "Advanced object-oriented programming with Java 21 and Spring Boot",
                6,
                teacherUser.getId()
        );

        MvcResult modResult = mockMvc.perform(post("/api/v1/semesters/" + semester.id() + "/modules")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(modReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.teacherName").value("Alan Smith"))
                .andReturn();

        ModuleResponse module = objectMapper.readValue(
                modResult.getResponse().getContentAsString(), ModuleResponse.class);

        // 4. Other teacher cannot manage enrollments for this module (ownership check)
        EnrollStudentRequest enrollReq = new EnrollStudentRequest(studentUser.getId());
        mockMvc.perform(post("/api/v1/modules/" + module.id() + "/enrollments")
                        .header("Authorization", "Bearer " + otherTeacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(enrollReq)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        // 5. Assigned teacher successfully enrolls Student
        MvcResult enrollResult = mockMvc.perform(post("/api/v1/modules/" + module.id() + "/enrollments")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(enrollReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentEmail").value("alice.student@uniflow.edu"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn();

        EnrollmentResponse enrollment = objectMapper.readValue(
                enrollResult.getResponse().getContentAsString(), EnrollmentResponse.class);

        // 6. Student queries their own enrollments
        mockMvc.perform(get("/api/v1/students/" + studentUser.getId() + "/enrollments")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].moduleId").value(module.id().toString()))
                .andExpect(jsonPath("$[0].studentEmail").value("alice.student@uniflow.edu"));

        // 7. Student drops enrollment
        mockMvc.perform(delete("/api/v1/modules/" + module.id() + "/enrollments/" + studentUser.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isNoContent());

        // 8. Verify enrollment is dropped
        mockMvc.perform(get("/api/v1/modules/" + module.id() + "/enrollments")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
