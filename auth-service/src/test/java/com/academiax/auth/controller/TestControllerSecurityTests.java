package com.academiax.auth.controller;

import com.academiax.auth.entity.Role;
import com.academiax.auth.security.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@org.junit.jupiter.api.Disabled("Disabled legacy local JWT tests")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TestControllerSecurityTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Test
    void unauthenticatedRequest_Returns401Unauthorized() throws Exception {
        mockMvc.perform(get("/student/test"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Authentication is required"));
    }

    @Test
    void invalidToken_Returns401Unauthorized() throws Exception {
        mockMvc.perform(get("/student/test")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    @Test
    void expiredToken_Returns401Unauthorized() throws Exception {
        JwtTokenProvider shortLivedProvider = new JwtTokenProvider();
        ReflectionTestUtils.setField(shortLivedProvider, "jwtSecret", "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970");
        ReflectionTestUtils.setField(shortLivedProvider, "jwtExpirationMs", -1000L); // Expired

        String expiredToken = shortLivedProvider.generateToken("student1", Role.STUDENT);

        mockMvc.perform(get("/student/test")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    @Test
    void studentToken_AccessStudentTest_Returns200Ok() throws Exception {
        String studentToken = jwtTokenProvider.generateToken("student1", Role.STUDENT);

        mockMvc.perform(get("/student/test")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Student access granted"))
                .andExpect(jsonPath("$.role").value("STUDENT"));
    }

    @Test
    void studentToken_AccessAdminTest_Returns403Forbidden() throws Exception {
        String studentToken = jwtTokenProvider.generateToken("student1", Role.STUDENT);

        mockMvc.perform(get("/admin/test")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Forbidden"))
                .andExpect(jsonPath("$.message").value("You do not have permission to access this resource"));
    }

    @Test
    void instructorToken_AccessInstructorTest_Returns200Ok() throws Exception {
        String instructorToken = jwtTokenProvider.generateToken("instructor1", Role.INSTRUCTOR);

        mockMvc.perform(get("/instructor/test")
                        .header("Authorization", "Bearer " + instructorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Instructor access granted"))
                .andExpect(jsonPath("$.role").value("INSTRUCTOR"));
    }

    @Test
    void adminToken_AccessAdminTest_Returns200Ok() throws Exception {
        String adminToken = jwtTokenProvider.generateToken("admin1", Role.ADMIN);

        mockMvc.perform(get("/admin/test")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Admin access granted"))
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }
}
