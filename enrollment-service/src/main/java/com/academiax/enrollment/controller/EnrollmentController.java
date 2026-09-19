package com.academiax.enrollment.controller;

import com.academiax.enrollment.dto.CreateEnrollmentRequest;
import com.academiax.enrollment.dto.EnrollmentResponse;
import com.academiax.enrollment.service.EnrollmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collection;
import java.util.List;

@RestController
@RequestMapping
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @PostMapping({"", "/"})
    public ResponseEntity<EnrollmentResponse> createEnrollment(@Valid @RequestBody CreateEnrollmentRequest request,
                                                               Authentication authentication) {
        String username = authentication != null ? authentication.getName() : "anonymous";
        EnrollmentResponse response = enrollmentService.createEnrollment(request, username);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/me")
    public ResponseEntity<List<EnrollmentResponse>> getMyEnrollments(Authentication authentication) {
        String username = authentication != null ? authentication.getName() : "anonymous";
        List<EnrollmentResponse> enrollments = enrollmentService.getStudentEnrollments(username);
        return ResponseEntity.ok(enrollments);
    }

    @GetMapping({"", "/"})
    public ResponseEntity<List<EnrollmentResponse>> getAllEnrollments(Authentication authentication) {
        Collection<? extends GrantedAuthority> authorities = authentication != null ? authentication.getAuthorities() : List.of();
        List<EnrollmentResponse> enrollments = enrollmentService.getAllEnrollments(authorities);
        return ResponseEntity.ok(enrollments);
    }

    @GetMapping("/{id}")
    public ResponseEntity<EnrollmentResponse> getEnrollmentById(@PathVariable("id") Long id,
                                                                 Authentication authentication) {
        String username = authentication != null ? authentication.getName() : "anonymous";
        Collection<? extends GrantedAuthority> authorities = authentication != null ? authentication.getAuthorities() : List.of();
        EnrollmentResponse enrollment = enrollmentService.getEnrollmentById(id, username, authorities);
        return ResponseEntity.ok(enrollment);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancelEnrollment(@PathVariable("id") Long id,
                                                  Authentication authentication) {
        String username = authentication != null ? authentication.getName() : "anonymous";
        Collection<? extends GrantedAuthority> authorities = authentication != null ? authentication.getAuthorities() : List.of();
        enrollmentService.cancelEnrollment(id, username, authorities);
        return ResponseEntity.noContent().build();
    }
}
