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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional
public class EnrollmentServiceImpl implements EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final CourseClient courseClient;
    private final com.academiax.enrollment.client.PaymentClient paymentClient;

    @org.springframework.beans.factory.annotation.Autowired
    public EnrollmentServiceImpl(EnrollmentRepository enrollmentRepository,
                                  CourseClient courseClient,
                                  @org.springframework.beans.factory.annotation.Autowired(required = false) com.academiax.enrollment.client.PaymentClient paymentClient) {
        this.enrollmentRepository = enrollmentRepository;
        this.courseClient = courseClient;
        this.paymentClient = paymentClient;
    }

    @Override
    public EnrollmentResponse createEnrollment(CreateEnrollmentRequest request, String studentUsername) {
        Long courseId = request.getCourseId();

        if (enrollmentRepository.existsByStudentUsernameAndCourseIdAndStatus(studentUsername, courseId, EnrollmentStatus.ENROLLED)) {
            throw new DuplicateEnrollmentException("Student " + studentUsername + " is already enrolled in course " + courseId);
        }

        CourseDto course;
        try {
            course = courseClient.getCourseById(courseId);
        } catch (FeignException.NotFound e) {
            throw new CourseUnavailableException("Course with id " + courseId + " does not exist");
        } catch (Exception e) {
            throw new CourseUnavailableException("Failed to fetch course details: " + e.getMessage());
        }

        if (course == null || !"ACTIVE".equalsIgnoreCase(course.getStatus())) {
            throw new CourseUnavailableException("Course is not active for enrollment");
        }

        if (course.getEnrollmentDeadline() != null && course.getEnrollmentDeadline().isBefore(LocalDateTime.now())) {
            throw new CourseUnavailableException("Course enrollment deadline has passed");
        }

        if (course.getAvailableSeats() != null && course.getAvailableSeats() <= 0) {
            throw new CourseUnavailableException("No available seats in course");
        }

        try {
            var response = courseClient.reserveSeat(courseId);
            if (!response.getStatusCode().is2xxSuccessful()) {
                throw new CourseUnavailableException("Failed to reserve seat in course " + courseId);
            }
        } catch (FeignException e) {
            throw new CourseUnavailableException("Failed to reserve seat in course " + courseId + ": " + e.getMessage());
        }

        Enrollment enrollment;
        Optional<Enrollment> existingOpt = enrollmentRepository.findByStudentUsernameAndCourseId(studentUsername, courseId);
        if (existingOpt.isPresent()) {
            enrollment = existingOpt.get();
            enrollment.setStatus(EnrollmentStatus.ENROLLED);
            enrollment.setEnrolledAt(LocalDateTime.now());
            enrollment.setUpdatedAt(LocalDateTime.now());
        } else {
            enrollment = new Enrollment();
            enrollment.setStudentUsername(studentUsername);
            enrollment.setCourseId(courseId);
            enrollment.setStatus(EnrollmentStatus.ENROLLED);
        }

        Enrollment savedEnrollment;
        try {
            savedEnrollment = enrollmentRepository.save(enrollment);
        } catch (Exception ex) {
            try {
                courseClient.releaseSeat(courseId);
            } catch (Exception releaseEx) {
            }
            throw ex;
        }

        return EnrollmentResponse.fromEntity(savedEnrollment);
    }

    @Override
    @Transactional(readOnly = true)
    public List<EnrollmentResponse> getStudentEnrollments(String studentUsername) {
        return enrollmentRepository.findByStudentUsername(studentUsername).stream()
                .map(EnrollmentResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public EnrollmentResponse getEnrollmentById(Long id, String authenticatedUsername, Collection<? extends GrantedAuthority> authorities) {
        Enrollment enrollment = enrollmentRepository.findById(id)
                .orElseThrow(() -> new EnrollmentNotFoundException("Enrollment with id " + id + " does not exist"));

        if (!isAdmin(authorities) && !enrollment.getStudentUsername().equalsIgnoreCase(authenticatedUsername)) {
            throw new AccessDeniedException("You do not have permission to access this enrollment");
        }

        return EnrollmentResponse.fromEntity(enrollment);
    }

    @Override
    public void cancelEnrollment(Long id, String authenticatedUsername, Collection<? extends GrantedAuthority> authorities) {
        Enrollment enrollment = enrollmentRepository.findById(id)
                .orElseThrow(() -> new EnrollmentNotFoundException("Enrollment with id " + id + " does not exist"));

        if (!isAdmin(authorities) && !enrollment.getStudentUsername().equalsIgnoreCase(authenticatedUsername)) {
            throw new AccessDeniedException("You do not have permission to cancel this enrollment");
        }

        if (enrollment.getStatus() == EnrollmentStatus.CANCELLED) {
            return;
        }

        enrollment.setStatus(EnrollmentStatus.CANCELLED);
        enrollmentRepository.save(enrollment);

        try {
            courseClient.releaseSeat(enrollment.getCourseId());
        } catch (Exception e) {
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<EnrollmentResponse> getAllEnrollments(Collection<? extends GrantedAuthority> authorities) {
        if (!isAdmin(authorities)) {
            throw new AccessDeniedException("Only Administrators can view all system enrollments");
        }
        return enrollmentRepository.findAll().stream()
                .map(EnrollmentResponse::fromEntity)
                .collect(Collectors.toList());
    }

    private boolean isAdmin(Collection<? extends GrantedAuthority> authorities) {
        if (authorities == null) return false;
        return authorities.stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ADMIN"));
    }
}
