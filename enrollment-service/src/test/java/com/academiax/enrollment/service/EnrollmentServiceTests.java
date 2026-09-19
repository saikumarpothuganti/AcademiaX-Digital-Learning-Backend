package com.academiax.enrollment.service;

import com.academiax.enrollment.client.CourseClient;
import com.academiax.enrollment.dto.CourseDto;
import com.academiax.enrollment.dto.CreateEnrollmentRequest;
import com.academiax.enrollment.dto.EnrollmentResponse;
import com.academiax.enrollment.entity.Enrollment;
import com.academiax.enrollment.entity.EnrollmentStatus;
import com.academiax.enrollment.exception.CourseUnavailableException;
import com.academiax.enrollment.exception.DuplicateEnrollmentException;
import com.academiax.enrollment.exception.EnrollmentNotFoundException;
import com.academiax.enrollment.repository.EnrollmentRepository;
import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EnrollmentServiceTests {

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private CourseClient courseClient;

    @Mock
    private com.academiax.enrollment.client.PaymentClient paymentClient;

    @InjectMocks
    private EnrollmentServiceImpl enrollmentService;

    private CourseDto sampleCourse;
    private Enrollment sampleEnrollment;

    @BeforeEach
    void setUp() {
        sampleCourse = new CourseDto(1L, "CS101", "Intro CS", "Desc", "instructor1", 30, 10, LocalDateTime.now().plusDays(5), "ACTIVE");
        sampleEnrollment = new Enrollment(10L, "student1", 1L, EnrollmentStatus.ENROLLED);
    }

    @Test
    void createEnrollment_Success() {
        CreateEnrollmentRequest req = new CreateEnrollmentRequest(1L);

        when(enrollmentRepository.existsByStudentUsernameAndCourseIdAndStatus("student1", 1L, EnrollmentStatus.ENROLLED)).thenReturn(false);
        when(courseClient.getCourseById(1L)).thenReturn(sampleCourse);
        when(courseClient.reserveSeat(1L)).thenReturn(ResponseEntity.ok().build());
        when(enrollmentRepository.findByStudentUsernameAndCourseId("student1", 1L)).thenReturn(Optional.empty());
        when(enrollmentRepository.save(any(Enrollment.class))).thenReturn(sampleEnrollment);

        EnrollmentResponse response = enrollmentService.createEnrollment(req, "student1");

        assertNotNull(response);
        assertEquals(10L, response.getId());
        assertEquals("student1", response.getStudentUsername());
        assertEquals(1L, response.getCourseId());
        assertEquals(EnrollmentStatus.ENROLLED, response.getStatus());

        verify(courseClient, times(1)).reserveSeat(1L);
        verify(enrollmentRepository, times(1)).save(any(Enrollment.class));
    }

    @Test
    void createEnrollment_DuplicateActive_ThrowsException() {
        CreateEnrollmentRequest req = new CreateEnrollmentRequest(1L);

        when(enrollmentRepository.existsByStudentUsernameAndCourseIdAndStatus("student1", 1L, EnrollmentStatus.ENROLLED)).thenReturn(true);

        assertThrows(DuplicateEnrollmentException.class, () -> enrollmentService.createEnrollment(req, "student1"));
    }

    @Test
    void createEnrollment_CourseNotFound_ThrowsException() {
        CreateEnrollmentRequest req = new CreateEnrollmentRequest(99L);
        Request feignRequest = Request.create(Request.HttpMethod.GET, "/99", new HashMap<>(), null, new RequestTemplate());

        when(enrollmentRepository.existsByStudentUsernameAndCourseIdAndStatus("student1", 99L, EnrollmentStatus.ENROLLED)).thenReturn(false);
        when(courseClient.getCourseById(99L)).thenThrow(new FeignException.NotFound("Not found", feignRequest, null, null));

        assertThrows(CourseUnavailableException.class, () -> enrollmentService.createEnrollment(req, "student1"));
    }

    @Test
    void createEnrollment_CourseInactive_ThrowsException() {
        CreateEnrollmentRequest req = new CreateEnrollmentRequest(1L);
        sampleCourse.setStatus("INACTIVE");

        when(enrollmentRepository.existsByStudentUsernameAndCourseIdAndStatus("student1", 1L, EnrollmentStatus.ENROLLED)).thenReturn(false);
        when(courseClient.getCourseById(1L)).thenReturn(sampleCourse);

        assertThrows(CourseUnavailableException.class, () -> enrollmentService.createEnrollment(req, "student1"));
    }

    @Test
    void createEnrollment_DeadlinePassed_ThrowsException() {
        CreateEnrollmentRequest req = new CreateEnrollmentRequest(1L);
        sampleCourse.setEnrollmentDeadline(LocalDateTime.now().minusDays(1));

        when(enrollmentRepository.existsByStudentUsernameAndCourseIdAndStatus("student1", 1L, EnrollmentStatus.ENROLLED)).thenReturn(false);
        when(courseClient.getCourseById(1L)).thenReturn(sampleCourse);

        assertThrows(CourseUnavailableException.class, () -> enrollmentService.createEnrollment(req, "student1"));
    }

    @Test
    void createEnrollment_NoAvailableSeats_ThrowsException() {
        CreateEnrollmentRequest req = new CreateEnrollmentRequest(1L);
        sampleCourse.setAvailableSeats(0);

        when(enrollmentRepository.existsByStudentUsernameAndCourseIdAndStatus("student1", 1L, EnrollmentStatus.ENROLLED)).thenReturn(false);
        when(courseClient.getCourseById(1L)).thenReturn(sampleCourse);

        assertThrows(CourseUnavailableException.class, () -> enrollmentService.createEnrollment(req, "student1"));
    }

    @Test
    void createEnrollment_ReserveSeatFails_ThrowsException() {
        CreateEnrollmentRequest req = new CreateEnrollmentRequest(1L);

        when(enrollmentRepository.existsByStudentUsernameAndCourseIdAndStatus("student1", 1L, EnrollmentStatus.ENROLLED)).thenReturn(false);
        when(courseClient.getCourseById(1L)).thenReturn(sampleCourse);
        when(courseClient.reserveSeat(1L)).thenReturn(ResponseEntity.badRequest().build());

        assertThrows(CourseUnavailableException.class, () -> enrollmentService.createEnrollment(req, "student1"));
    }

    @Test
    void createEnrollment_RepositoryFails_CompensatesReleaseSeat() {
        CreateEnrollmentRequest req = new CreateEnrollmentRequest(1L);

        when(enrollmentRepository.existsByStudentUsernameAndCourseIdAndStatus("student1", 1L, EnrollmentStatus.ENROLLED)).thenReturn(false);
        when(courseClient.getCourseById(1L)).thenReturn(sampleCourse);
        when(courseClient.reserveSeat(1L)).thenReturn(ResponseEntity.ok().build());
        when(enrollmentRepository.findByStudentUsernameAndCourseId("student1", 1L)).thenReturn(Optional.empty());
        when(enrollmentRepository.save(any(Enrollment.class))).thenThrow(new RuntimeException("DB Save Error"));

        assertThrows(RuntimeException.class, () -> enrollmentService.createEnrollment(req, "student1"));
        verify(courseClient, times(1)).releaseSeat(1L);
    }

    @Test
    void createEnrollment_DoesNotAutomaticallyCreatePayment() {
        CreateEnrollmentRequest req = new CreateEnrollmentRequest(1L);

        when(enrollmentRepository.existsByStudentUsernameAndCourseIdAndStatus("student1", 1L, EnrollmentStatus.ENROLLED)).thenReturn(false);
        when(courseClient.getCourseById(1L)).thenReturn(sampleCourse);
        when(courseClient.reserveSeat(1L)).thenReturn(ResponseEntity.ok().build());
        when(enrollmentRepository.findByStudentUsernameAndCourseId("student1", 1L)).thenReturn(Optional.empty());
        when(enrollmentRepository.save(any(Enrollment.class))).thenReturn(sampleEnrollment);

        EnrollmentResponse response = enrollmentService.createEnrollment(req, "student1");

        assertNotNull(response);
        assertEquals(10L, response.getId());
        assertNull(response.getPaymentId());
        assertNull(response.getPaymentStatus());
        assertNull(response.getTransactionReference());

        verify(courseClient, times(1)).reserveSeat(1L);
        verify(enrollmentRepository, times(1)).save(any(Enrollment.class));
        verifyNoInteractions(paymentClient);
    }

    @Test
    void getStudentEnrollments_ReturnsList() {
        when(enrollmentRepository.findByStudentUsername("student1")).thenReturn(List.of(sampleEnrollment));

        List<EnrollmentResponse> result = enrollmentService.getStudentEnrollments("student1");

        assertEquals(1, result.size());
        assertEquals("student1", result.get(0).getStudentUsername());
    }

    @Test
    void getEnrollmentById_OwnEnrollment_Success() {
        when(enrollmentRepository.findById(10L)).thenReturn(Optional.of(sampleEnrollment));

        EnrollmentResponse response = enrollmentService.getEnrollmentById(10L, "student1", List.of(new SimpleGrantedAuthority("ROLE_STUDENT")));

        assertNotNull(response);
        assertEquals(10L, response.getId());
    }

    @Test
    void getEnrollmentById_AnotherStudent_ThrowsForbidden() {
        when(enrollmentRepository.findById(10L)).thenReturn(Optional.of(sampleEnrollment));

        assertThrows(AccessDeniedException.class, () -> enrollmentService.getEnrollmentById(10L, "student2", List.of(new SimpleGrantedAuthority("ROLE_STUDENT"))));
    }

    @Test
    void getEnrollmentById_AdminAccess_Success() {
        when(enrollmentRepository.findById(10L)).thenReturn(Optional.of(sampleEnrollment));

        EnrollmentResponse response = enrollmentService.getEnrollmentById(10L, "adminUser", List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        assertNotNull(response);
        assertEquals(10L, response.getId());
    }

    @Test
    void getEnrollmentById_NotFound_ThrowsException() {
        when(enrollmentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(EnrollmentNotFoundException.class, () -> enrollmentService.getEnrollmentById(99L, "student1", List.of(new SimpleGrantedAuthority("ROLE_STUDENT"))));
    }

    @Test
    void cancelEnrollment_OwnEnrollment_Success() {
        when(enrollmentRepository.findById(10L)).thenReturn(Optional.of(sampleEnrollment));
        when(enrollmentRepository.save(any(Enrollment.class))).thenReturn(sampleEnrollment);
        when(courseClient.releaseSeat(1L)).thenReturn(ResponseEntity.ok().build());

        enrollmentService.cancelEnrollment(10L, "student1", List.of(new SimpleGrantedAuthority("ROLE_STUDENT")));

        assertEquals(EnrollmentStatus.CANCELLED, sampleEnrollment.getStatus());
        verify(courseClient, times(1)).releaseSeat(1L);
    }

    @Test
    void cancelEnrollment_AnotherStudent_ThrowsForbidden() {
        when(enrollmentRepository.findById(10L)).thenReturn(Optional.of(sampleEnrollment));

        assertThrows(AccessDeniedException.class, () -> enrollmentService.cancelEnrollment(10L, "student2", List.of(new SimpleGrantedAuthority("ROLE_STUDENT"))));
    }

    @Test
    void cancelEnrollment_AdminAccess_Success() {
        when(enrollmentRepository.findById(10L)).thenReturn(Optional.of(sampleEnrollment));
        when(enrollmentRepository.save(any(Enrollment.class))).thenReturn(sampleEnrollment);
        when(courseClient.releaseSeat(1L)).thenReturn(ResponseEntity.ok().build());

        enrollmentService.cancelEnrollment(10L, "adminUser", List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        assertEquals(EnrollmentStatus.CANCELLED, sampleEnrollment.getStatus());
        verify(courseClient, times(1)).releaseSeat(1L);
    }

    @Test
    void getAllEnrollments_AdminAccess_Success() {
        when(enrollmentRepository.findAll()).thenReturn(List.of(sampleEnrollment));

        List<EnrollmentResponse> responses = enrollmentService.getAllEnrollments(List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        assertNotNull(responses);
        assertEquals(1, responses.size());
        assertEquals("student1", responses.get(0).getStudentUsername());
    }

    @Test
    void getAllEnrollments_StudentRole_ThrowsForbidden() {
        assertThrows(AccessDeniedException.class, () -> enrollmentService.getAllEnrollments(List.of(new SimpleGrantedAuthority("ROLE_STUDENT"))));
    }
}
