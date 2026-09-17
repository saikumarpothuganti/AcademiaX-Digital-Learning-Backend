package com.academiax.enrollment.service;

import com.academiax.enrollment.dto.CreateEnrollmentRequest;
import com.academiax.enrollment.dto.EnrollmentResponse;
import java.util.List;

public interface EnrollmentService {

    EnrollmentResponse createEnrollment(CreateEnrollmentRequest request, String studentUsername);

    List<EnrollmentResponse> getStudentEnrollments(String studentUsername);

    EnrollmentResponse getEnrollmentById(Long id, String studentUsername);

    void cancelEnrollment(Long id, String studentUsername);
}
