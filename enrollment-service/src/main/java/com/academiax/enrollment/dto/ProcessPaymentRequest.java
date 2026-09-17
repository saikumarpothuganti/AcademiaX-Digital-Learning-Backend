package com.academiax.enrollment.dto;

import java.math.BigDecimal;

public class ProcessPaymentRequest {

    private Long enrollmentId;
    private String studentUsername;
    private Long courseId;
    private BigDecimal amount;
    private String currency = "INR";

    public ProcessPaymentRequest() {
    }

    public ProcessPaymentRequest(Long enrollmentId, String studentUsername, Long courseId, BigDecimal amount, String currency) {
        this.enrollmentId = enrollmentId;
        this.studentUsername = studentUsername;
        this.courseId = courseId;
        this.amount = amount;
        this.currency = currency != null ? currency : "INR";
    }

    public Long getEnrollmentId() {
        return enrollmentId;
    }

    public void setEnrollmentId(Long enrollmentId) {
        this.enrollmentId = enrollmentId;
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

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }
}
