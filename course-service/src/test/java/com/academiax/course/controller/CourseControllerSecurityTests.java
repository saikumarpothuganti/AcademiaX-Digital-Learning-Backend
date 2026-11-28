package com.academiax.course.controller;

import com.academiax.course.dto.CourseResponse;
import com.academiax.course.dto.CreateCourseRequest;
import com.academiax.course.dto.UpdateCourseRequest;
import com.academiax.course.entity.Course;
import com.academiax.course.entity.CourseStatus;
import com.academiax.course.repository.CourseRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"eureka.client.enabled=false"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
// Re-enabled for native JWT security verification
class CourseControllerSecurityTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        courseRepository.deleteAll();
    }

    @Test
    void unauthenticatedAccess_Returns401() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error", is("Unauthorized")));
    }

    @Test
    @WithMockUser(username = "student1", authorities = {"ROLE_STUDENT"})
    void student_GetCourses_Returns200() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "student1", authorities = {"ROLE_STUDENT"})
    void student_CreateCourse_Returns403() throws Exception {
        CreateCourseRequest req = new CreateCourseRequest("CS101", "Title", "Desc", 50, LocalDateTime.now().plusDays(5));

        mockMvc.perform(post("/")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error", is("Forbidden")));
    }

    @Test
    @WithMockUser(username = "student1", authorities = {"ROLE_STUDENT"})
    void student_DeleteCourse_Returns403() throws Exception {
        mockMvc.perform(delete("/1"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "instructor1", authorities = {"ROLE_INSTRUCTOR"})
    void instructor_CreateCourse_Returns201() throws Exception {
        CreateCourseRequest req = new CreateCourseRequest("CS101", "Intro to CS", "Desc", 60, LocalDateTime.now().plusDays(10));

        mockMvc.perform(post("/")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.courseCode", is("CS101")))
                .andExpect(jsonPath("$.instructorUsername", is("instructor1")))
                .andExpect(jsonPath("$.status", is("ACTIVE")));
    }

    @Test
    @WithMockUser(username = "instructor1", authorities = {"ROLE_INSTRUCTOR"})
    void createCourse_MissingTitle_Returns400() throws Exception {
        CreateCourseRequest req = new CreateCourseRequest("CS102", "", "Desc", 60, LocalDateTime.now().plusDays(10));

        mockMvc.perform(post("/")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("Validation failed")));
    }

    @Test
    @WithMockUser(username = "instructor1", authorities = {"ROLE_INSTRUCTOR"})
    void createCourse_InvalidCapacity_Returns400() throws Exception {
        CreateCourseRequest req = new CreateCourseRequest("CS103", "Title", "Desc", 0, LocalDateTime.now().plusDays(10));

        mockMvc.perform(post("/")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "instructor1", authorities = {"ROLE_INSTRUCTOR"})
    void createCourse_MissingDeadline_Returns400() throws Exception {
        CreateCourseRequest req = new CreateCourseRequest("CS104", "Title", "Desc", 50, null);

        mockMvc.perform(post("/")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "instructor1", authorities = {"ROLE_INSTRUCTOR"})
    void duplicateCourseCode_Returns409() throws Exception {
        Course existing = new Course(null, "CS101", "Title", "Desc", "instructor1", 60, LocalDateTime.now().plusDays(10), CourseStatus.ACTIVE);
        courseRepository.save(existing);

        CreateCourseRequest req = new CreateCourseRequest("CS101", "Title 2", "Desc 2", 50, LocalDateTime.now().plusDays(5));

        mockMvc.perform(post("/")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error", is("Duplicate course code")));
    }

    @Test
    @WithMockUser(username = "instructor1", authorities = {"ROLE_INSTRUCTOR"})
    void getNonExistentCourse_Returns404() throws Exception {
        mockMvc.perform(get("/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error", is("Course not found")));
    }

    @Test
    @WithMockUser(username = "instructor1", authorities = {"ROLE_INSTRUCTOR"})
    void updateCourse_Owner_Returns200() throws Exception {
        Course course = new Course(null, "CS105", "Title", "Desc", "instructor1", 60, LocalDateTime.now().plusDays(10), CourseStatus.ACTIVE);
        Course saved = courseRepository.save(course);

        UpdateCourseRequest updateReq = new UpdateCourseRequest("Updated Title", "Updated Desc", 70, LocalDateTime.now().plusDays(15), CourseStatus.ACTIVE);

        mockMvc.perform(put("/" + saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("Updated Title")));
    }

    @Test
    @WithMockUser(username = "instructor2", authorities = {"ROLE_INSTRUCTOR"})
    void updateCourse_NonOwnerInstructor_Returns403() throws Exception {
        Course course = new Course(null, "CS106", "Title", "Desc", "instructor1", 60, LocalDateTime.now().plusDays(10), CourseStatus.ACTIVE);
        Course saved = courseRepository.save(course);

        UpdateCourseRequest updateReq = new UpdateCourseRequest("Updated Title", "Updated Desc", 70, LocalDateTime.now().plusDays(15), CourseStatus.ACTIVE);

        mockMvc.perform(put("/" + saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "instructor1", authorities = {"ROLE_INSTRUCTOR"})
    void deleteCourse_Owner_Returns204() throws Exception {
        Course course = new Course(null, "CS107", "Title", "Desc", "instructor1", 60, LocalDateTime.now().plusDays(10), CourseStatus.ACTIVE);
        Course saved = courseRepository.save(course);

        mockMvc.perform(delete("/" + saved.getId()))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(username = "adminUser", authorities = {"ROLE_ADMIN"})
    void admin_CanCreateUpdateDeleteAnyCourse() throws Exception {
        CreateCourseRequest createReq = new CreateCourseRequest("CS201", "Admin Course", "Desc", 100, LocalDateTime.now().plusDays(30));
        String responseStr = mockMvc.perform(post("/")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        CourseResponse created = objectMapper.readValue(responseStr, CourseResponse.class);

        UpdateCourseRequest updateReq = new UpdateCourseRequest("Admin Course Updated", "Desc Updated", 120, LocalDateTime.now().plusDays(30), CourseStatus.ACTIVE);
        mockMvc.perform(put("/" + created.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/" + created.getId()))
                .andExpect(status().isNoContent());
    }
}
