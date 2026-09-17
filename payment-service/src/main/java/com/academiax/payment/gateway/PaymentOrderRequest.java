package com.academiax.payment.gateway;

import java.math.BigDecimal;

public class PaymentOrderRequest {
    private Long enrollmentId;
    private Long courseId;
    private String studentUsername;
    private BigDecimal amount;
    private String currency;

    public PaymentOrderRequest() {
    }

    public PaymentOrderRequest(Long enrollmentId, Long courseId, String studentUsername, BigDecimal amount, String currency) {
        this.enrollmentId = enrollmentId;
        this.courseId = courseId;
        this.studentUsername = studentUsername;
        this.amount = amount;
        this.currency = currency;
    }

    public Long getEnrollmentId() {
        return enrollmentId;
    }

    public void setEnrollmentId(Long enrollmentId) {
        this.enrollmentId = enrollmentId;
    }

    public Long getCourseId() {
        return courseId;
    }

    public void setCourseId(Long courseId) {
        this.courseId = courseId;
    }

    public String getStudentUsername() {
        return studentUsername;
    }

    public void setStudentUsername(String studentUsername) {
        this.studentUsername = studentUsername;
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
