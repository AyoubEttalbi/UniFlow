package com.uniflow.backend.identity;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.uniflow.shared.dto.AdminUserResponse;
import com.uniflow.shared.dto.CreateUserRequest;
import com.uniflow.shared.dto.LoginRequest;
import com.uniflow.shared.dto.RefreshRequest;
import com.uniflow.shared.dto.TokenResponse;
import com.uniflow.shared.dto.UpdateUserRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class UserAdminIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    private String adminToken;

    @BeforeEach
    void loginAdmin() throws Exception {
        adminToken = login("admin@uniflow.edu", "Admin1234!").accessToken();
    }

    @Test
    void adminCreatesSearchesDisablesAndResetsUsers() throws Exception {
        String email = "new.teacher." + UUID.randomUUID().toString().substring(0, 8) + "@uniflow.edu";
        AdminUserResponse created = create(new CreateUserRequest(email, "Nora", "Haddad", "TEACHER", "Teacher1234!"));
        assertThat(created.roles()).containsExactly("TEACHER");
        assertThat(created.status()).isEqualTo("ACTIVE");

        // listed and searchable by role and by text
        mockMvc.perform(get("/api/v1/users").param("role", "TEACHER").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].email", hasItem(email)))
                .andExpect(jsonPath("$.content[*].roles[*]", everyItem(org.hamcrest.Matchers.is("TEACHER"))));
        mockMvc.perform(get("/api/v1/users").param("q", "nora hadd").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].email").value(email));

        // the new teacher can sign in
        TokenResponse teacherTokens = login(email, "Teacher1234!");

        // disabling blocks login and kills existing refresh tokens
        update(created.id(), new UpdateUserRequest("SUSPENDED", null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUSPENDED"));
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(new LoginRequest(email, "Teacher1234!"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ACCOUNT_INACTIVE"));
        mockMvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content(json(new RefreshRequest(teacherTokens.refreshToken()))))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/users").param("status", "SUSPENDED").header("Authorization", bearer(adminToken)))
                .andExpect(jsonPath("$.content[*].email", hasItem(email)));

        // re-enable + password reset: old password fails, new one works
        update(created.id(), new UpdateUserRequest("ACTIVE", "Changed1234!")).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(new LoginRequest(email, "Teacher1234!"))))
                .andExpect(status().isUnauthorized());
        login(email, "Changed1234!");

        // every change is audited
        mockMvc.perform(get("/api/v1/audit-logs").param("size", "50").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].action", hasItem("USER_CREATED")))
                .andExpect(jsonPath("$.content[*].action", hasItem("USER_STATUS_CHANGED")))
                .andExpect(jsonPath("$.content[*].action", hasItem("USER_PASSWORD_RESET")));
    }

    @Test
    void rejectsInvalidInputDuplicatesAndSelfDisable() throws Exception {
        String email = "dup." + UUID.randomUUID().toString().substring(0, 8) + "@uniflow.edu";
        create(new CreateUserRequest(email, "Sam", "Dup", "STUDENT", "Student1234!"));

        mockMvc.perform(post("/api/v1/users").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new CreateUserRequest(email.toUpperCase(), "Sam", "Dup", "STUDENT", "Student1234!"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_USED"));
        mockMvc.perform(post("/api/v1/users").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new CreateUserRequest("bad-role@uniflow.edu", "A", "B", "OWNER", "Student1234!"))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/users").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new CreateUserRequest("short-pass@uniflow.edu", "A", "B", "STUDENT", "short"))))
                .andExpect(status().isBadRequest());

        AdminUserResponse admin = objectMapper.readValue(mockMvc.perform(get("/api/v1/users")
                        .param("q", "admin@uniflow.edu").header("Authorization", bearer(adminToken)))
                .andReturn().getResponse().getContentAsString(), AdminPage.class).content()[0];
        update(admin.id(), new UpdateUserRequest("INACTIVE", null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CANNOT_DISABLE_SELF"));
        update(admin.id(), new UpdateUserRequest(null, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("NOTHING_TO_UPDATE"));
    }

    @Test
    void nonAdminsCannotManageUsers() throws Exception {
        String email = "plain." + UUID.randomUUID().toString().substring(0, 8) + "@uniflow.edu";
        create(new CreateUserRequest(email, "Plain", "Student", "STUDENT", "Student1234!"));
        String studentToken = login(email, "Student1234!").accessToken();

        mockMvc.perform(get("/api/v1/users").header("Authorization", bearer(studentToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/users").header("Authorization", bearer(studentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new CreateUserRequest("x@uniflow.edu", "X", "Y", "ADMIN", "Student1234!"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/users")).andExpect(status().isUnauthorized());
    }

    record AdminPage(AdminUserResponse[] content) {
    }

    private AdminUserResponse create(CreateUserRequest request) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/users").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content(json(request)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readValue(result.getResponse().getContentAsString(), AdminUserResponse.class);
    }

    private org.springframework.test.web.servlet.ResultActions update(UUID id, UpdateUserRequest request) throws Exception {
        return mockMvc.perform(patch("/api/v1/users/" + id).header("Authorization", bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON).content(json(request)));
    }

    private TokenResponse login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(new LoginRequest(email, password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readValue(result.getResponse().getContentAsString(), TokenResponse.class);
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }
}
