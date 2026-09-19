package com.academiax.course.service;

import com.academiax.course.dto.CourseResponse;
import com.academiax.course.dto.CreateCourseRequest;
import com.academiax.course.dto.UpdateCourseRequest;
import com.academiax.course.entity.Course;
import com.academiax.course.entity.CourseStatus;
import com.academiax.course.exception.CourseNotFoundException;
import com.academiax.course.exception.DuplicateCourseCodeException;
import com.academiax.course.repository.CourseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CourseServiceTests {

    @Mock
    private CourseRepository courseRepository;

    @InjectMocks
    private CourseServiceImpl courseService;

    private Course sampleCourse;

    @BeforeEach
    void setUp() {
        sampleCourse = new Course(1L, "CS101", "Intro to CS", "Desc", "instructor1", 60, LocalDateTime.now().plusDays(10), CourseStatus.ACTIVE);
    }

    @Test
    void createCourse_Success() {
        CreateCourseRequest req = new CreateCourseRequest("CS101", "Intro to CS", "Desc", 60, LocalDateTime.now().plusDays(10));
        when(courseRepository.existsByCourseCode("CS101")).thenReturn(false);
        when(courseRepository.save(any(Course.class))).thenReturn(sampleCourse);

        CourseResponse res = courseService.createCourse(req, "instructor1");

        assertNotNull(res);
        assertEquals("CS101", res.getCourseCode());
        assertEquals("instructor1", res.getInstructorUsername());
        verify(courseRepository, times(1)).save(any(Course.class));
    }

    @Test
    void createCourse_DuplicateCode_ThrowsException() {
        CreateCourseRequest req = new CreateCourseRequest("CS101", "Intro to CS", "Desc", 60, LocalDateTime.now().plusDays(10));
        when(courseRepository.existsByCourseCode("CS101")).thenReturn(true);

        assertThrows(DuplicateCourseCodeException.class, () -> courseService.createCourse(req, "instructor1"));
    }

    @Test
    void createCourse_InvalidCapacity_ThrowsException() {
        CreateCourseRequest req = new CreateCourseRequest("CS102", "Title", "Desc", 0, LocalDateTime.now().plusDays(10));
        when(courseRepository.existsByCourseCode("CS102")).thenReturn(false);

        assertThrows(IllegalArgumentException.class, () -> courseService.createCourse(req, "instructor1"));
    }

    @Test
    void createCourse_MissingDeadline_ThrowsException() {
        CreateCourseRequest req = new CreateCourseRequest("CS103", "Title", "Desc", 50, null);
        when(courseRepository.existsByCourseCode("CS103")).thenReturn(false);

        assertThrows(IllegalArgumentException.class, () -> courseService.createCourse(req, "instructor1"));
    }

    @Test
    void getAllCourses_ReturnsList() {
        when(courseRepository.findAll()).thenReturn(List.of(sampleCourse));

        List<CourseResponse> list = courseService.getAllCourses();

        assertEquals(1, list.size());
        assertEquals("CS101", list.get(0).getCourseCode());
    }

    @Test
    void getCourseById_Success() {
        when(courseRepository.findById(1L)).thenReturn(Optional.of(sampleCourse));

        CourseResponse res = courseService.getCourseById(1L);

        assertNotNull(res);
        assertEquals(1L, res.getId());
    }

    @Test
    void getCourseById_NotFound_ThrowsException() {
        when(courseRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(CourseNotFoundException.class, () -> courseService.getCourseById(99L));
    }

    @Test
    void updateCourse_OwnerSuccess() {
        UpdateCourseRequest req = new UpdateCourseRequest("Updated Title", "New Desc", 80, LocalDateTime.now().plusDays(20), CourseStatus.ACTIVE);
        when(courseRepository.findById(1L)).thenReturn(Optional.of(sampleCourse));
        when(courseRepository.save(any(Course.class))).thenReturn(sampleCourse);

        CourseResponse res = courseService.updateCourse(1L, req, "instructor1", List.of(new SimpleGrantedAuthority("ROLE_INSTRUCTOR")));

        assertNotNull(res);
        verify(courseRepository, times(1)).save(any(Course.class));
    }

    @Test
    void updateCourse_OwnerSuccess_WithTuitionFeeAndCapacityRecalculation() {
        java.math.BigDecimal newFee = new java.math.BigDecimal("750.00");
        UpdateCourseRequest req = new UpdateCourseRequest("Updated Title", "New Desc", 80, LocalDateTime.now().plusDays(20), CourseStatus.ACTIVE, newFee);
        when(courseRepository.findById(1L)).thenReturn(Optional.of(sampleCourse));
        when(courseRepository.save(any(Course.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CourseResponse res = courseService.updateCourse(1L, req, "instructor1", List.of(new SimpleGrantedAuthority("ROLE_INSTRUCTOR")));

        assertNotNull(res);
        assertEquals(new java.math.BigDecimal("750.00"), sampleCourse.getTuitionFee());
        assertEquals(80, sampleCourse.getCapacity());
        assertEquals(80, sampleCourse.getAvailableSeats());
        verify(courseRepository, times(1)).save(any(Course.class));
    }

    @Test
    void updateCourse_AnotherInstructor_ThrowsForbidden() {
        UpdateCourseRequest req = new UpdateCourseRequest("Updated Title", "New Desc", 80, LocalDateTime.now().plusDays(20), CourseStatus.ACTIVE);
        when(courseRepository.findById(1L)).thenReturn(Optional.of(sampleCourse));

        assertThrows(AccessDeniedException.class, () -> courseService.updateCourse(1L, req, "instructor2", List.of(new SimpleGrantedAuthority("ROLE_INSTRUCTOR"))));
    }

    @Test
    void updateCourse_AdminOverride_Success() {
        UpdateCourseRequest req = new UpdateCourseRequest("Updated Title", "New Desc", 80, LocalDateTime.now().plusDays(20), CourseStatus.ACTIVE);
        when(courseRepository.findById(1L)).thenReturn(Optional.of(sampleCourse));
        when(courseRepository.save(any(Course.class))).thenReturn(sampleCourse);

        CourseResponse res = courseService.updateCourse(1L, req, "adminUser", List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        assertNotNull(res);
        verify(courseRepository, times(1)).save(any(Course.class));
    }

    @Test
    void deleteCourse_OwnerSuccess() {
        when(courseRepository.findById(1L)).thenReturn(Optional.of(sampleCourse));

        courseService.deleteCourse(1L, "instructor1", List.of(new SimpleGrantedAuthority("ROLE_INSTRUCTOR")));

        verify(courseRepository, times(1)).delete(sampleCourse);
    }

    @Test
    void deleteCourse_AnotherInstructor_ThrowsForbidden() {
        when(courseRepository.findById(1L)).thenReturn(Optional.of(sampleCourse));

        assertThrows(AccessDeniedException.class, () -> courseService.deleteCourse(1L, "instructor2", List.of(new SimpleGrantedAuthority("ROLE_INSTRUCTOR"))));
    }

    @Test
    void deleteCourse_AdminOverride_Success() {
        when(courseRepository.findById(1L)).thenReturn(Optional.of(sampleCourse));

        courseService.deleteCourse(1L, "adminUser", List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        verify(courseRepository, times(1)).delete(sampleCourse);
    }

    @Test
    void getCoursesByInstructor_OwnCoursesSuccess() {
        when(courseRepository.findByInstructorUsername("instructor1")).thenReturn(List.of(sampleCourse));

        List<CourseResponse> list = courseService.getCoursesByInstructor("instructor1", "instructor1", List.of(new SimpleGrantedAuthority("ROLE_INSTRUCTOR")));

        assertEquals(1, list.size());
    }

    @Test
    void getCoursesByInstructor_OtherInstructor_ThrowsForbidden() {
        assertThrows(AccessDeniedException.class, () -> courseService.getCoursesByInstructor("instructor2", "instructor1", List.of(new SimpleGrantedAuthority("ROLE_INSTRUCTOR"))));
    }
}
