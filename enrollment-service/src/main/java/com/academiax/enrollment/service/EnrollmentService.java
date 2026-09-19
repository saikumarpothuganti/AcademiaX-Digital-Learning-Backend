package com.academiax.enrollment.service;

import com.academiax.enrollment.dto.CreateEnrollmentRequest;
import com.academiax.enrollment.dto.EnrollmentResponse;
import org.springframework.security.core.GrantedAuthority;
import java.util.Collection;
import java.util.List;

public interface EnrollmentService {

    EnrollmentResponse createEnrollment(CreateEnrollmentRequest request, String studentUsername);

    List<EnrollmentResponse> getStudentEnrollments(String studentUsername);

    EnrollmentResponse getEnrollmentById(Long id, String studentUsername, Collection<? extends GrantedAuthority> authorities);

    void cancelEnrollment(Long id, String studentUsername, Collection<? extends GrantedAuthority> authorities);

    List<EnrollmentResponse> getAllEnrollments(Collection<? extends GrantedAuthority> authorities);

    default EnrollmentResponse getEnrollmentById(Long id, String studentUsername) {
        return getEnrollmentById(id, studentUsername, List.of());
    }

    default void cancelEnrollment(Long id, String studentUsername) {
        cancelEnrollment(id, studentUsername, List.of());
    }
}
