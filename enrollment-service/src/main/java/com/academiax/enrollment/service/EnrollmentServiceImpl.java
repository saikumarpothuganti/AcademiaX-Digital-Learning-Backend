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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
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
                // log compensation failure
            }
            throw ex;
        }

        if (paymentClient != null) {
            try {
                java.math.BigDecimal amount = (course.getTuitionFee() != null) ? course.getTuitionFee() : new java.math.BigDecimal("500.00");
                com.academiax.enrollment.dto.ProcessPaymentRequest pReq = new com.academiax.enrollment.dto.ProcessPaymentRequest(
                        savedEnrollment.getId(), studentUsername, courseId, amount, "INR"
                );
                com.academiax.enrollment.dto.PaymentResponseDto pRes = paymentClient.processPayment(pReq);

                EnrollmentResponse resp = EnrollmentResponse.fromEntity(savedEnrollment);
                if (pRes != null) {
                    resp.setPaymentId(pRes.getId());
                    resp.setPaymentStatus(pRes.getStatus());
                    resp.setTransactionReference(pRes.getTransactionReference());
                }
                return resp;
            } catch (Exception pEx) {
                try {
                    enrollmentRepository.delete(savedEnrollment);
                } catch (Exception dEx) {
                    // log delete failure
                }
                try {
                    courseClient.releaseSeat(courseId);
                } catch (Exception rEx) {
                    // log release failure
                }
                throw new CourseUnavailableException("Payment processing failed: " + pEx.getMessage());
            }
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
    public EnrollmentResponse getEnrollmentById(Long id, String studentUsername) {
        Enrollment enrollment = enrollmentRepository.findByIdAndStudentUsername(id, studentUsername)
                .orElseThrow(() -> new EnrollmentNotFoundException("Enrollment with id " + id + " not found for student " + studentUsername));
        return EnrollmentResponse.fromEntity(enrollment);
    }

    @Override
    public void cancelEnrollment(Long id, String studentUsername) {
        Enrollment enrollment = enrollmentRepository.findByIdAndStudentUsername(id, studentUsername)
                .orElseThrow(() -> new EnrollmentNotFoundException("Enrollment with id " + id + " not found for student " + studentUsername));

        if (enrollment.getStatus() == EnrollmentStatus.CANCELLED) {
            return;
        }

        enrollment.setStatus(EnrollmentStatus.CANCELLED);
        enrollmentRepository.save(enrollment);

        try {
            courseClient.releaseSeat(enrollment.getCourseId());
        } catch (Exception e) {
            // log release failure if needed
        }
    }
}
