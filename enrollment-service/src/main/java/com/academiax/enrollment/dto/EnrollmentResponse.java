package com.academiax.enrollment.dto;

import com.academiax.enrollment.entity.Enrollment;
import com.academiax.enrollment.entity.EnrollmentStatus;
import java.time.LocalDateTime;

public class EnrollmentResponse {

    private Long id;
    private String studentUsername;
    private Long courseId;
    private EnrollmentStatus status;
    private LocalDateTime enrolledAt;
    private LocalDateTime updatedAt;
    private Long paymentId;
    private String paymentStatus;
    private String transactionReference;

    public EnrollmentResponse() {
    }

    public EnrollmentResponse(Long id, String studentUsername, Long courseId, EnrollmentStatus status, LocalDateTime enrolledAt, LocalDateTime updatedAt) {
        this(id, studentUsername, courseId, status, enrolledAt, updatedAt, null, null, null);
    }

    public EnrollmentResponse(Long id, String studentUsername, Long courseId, EnrollmentStatus status, LocalDateTime enrolledAt, LocalDateTime updatedAt, Long paymentId, String paymentStatus, String transactionReference) {
        this.id = id;
        this.studentUsername = studentUsername;
        this.courseId = courseId;
        this.status = status;
        this.enrolledAt = enrolledAt;
        this.updatedAt = updatedAt;
        this.paymentId = paymentId;
        this.paymentStatus = paymentStatus;
        this.transactionReference = transactionReference;
    }

    public static EnrollmentResponse fromEntity(Enrollment enrollment) {
        return new EnrollmentResponse(
                enrollment.getId(),
                enrollment.getStudentUsername(),
                enrollment.getCourseId(),
                enrollment.getStatus(),
                enrollment.getEnrolledAt(),
                enrollment.getUpdatedAt()
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getStudentUsername() {
        return studentUsername;
    }

    public void setStudentUsername(String studentUsername) {
        this.studentUsername = studentUsername;
    }

    public Long getCourseId() {
        return courseId;
    }

    public void setCourseId(Long courseId) {
        this.courseId = courseId;
    }

    public EnrollmentStatus getStatus() {
        return status;
    }

    public void setStatus(EnrollmentStatus status) {
        this.status = status;
    }

    public LocalDateTime getEnrolledAt() {
        return enrolledAt;
    }

    public void setEnrolledAt(LocalDateTime enrolledAt) {
        this.enrolledAt = enrolledAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Long getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(Long paymentId) {
        this.paymentId = paymentId;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public String getTransactionReference() {
        return transactionReference;
    }

    public void setTransactionReference(String transactionReference) {
        this.transactionReference = transactionReference;
    }
}
