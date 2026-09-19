package com.academiax.course.dto;

import com.academiax.course.entity.CourseStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public class UpdateCourseRequest {

    @NotBlank(message = "Title is required")
    private String title;

    private String description;

    @NotNull(message = "Capacity is required")
    @Min(value = 1, message = "Capacity must be greater than 0")
    private Integer capacity;

    @NotNull(message = "Enrollment deadline is required")
    private LocalDateTime enrollmentDeadline;

    private CourseStatus status;

    private java.math.BigDecimal tuitionFee;

    public UpdateCourseRequest() {
    }

    public UpdateCourseRequest(String title, String description, Integer capacity, LocalDateTime enrollmentDeadline, CourseStatus status) {
        this(title, description, capacity, enrollmentDeadline, status, null);
    }

    public UpdateCourseRequest(String title, String description, Integer capacity, LocalDateTime enrollmentDeadline, CourseStatus status, java.math.BigDecimal tuitionFee) {
        this.title = title;
        this.description = description;
        this.capacity = capacity;
        this.enrollmentDeadline = enrollmentDeadline;
        this.status = status;
        this.tuitionFee = tuitionFee;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }

    public LocalDateTime getEnrollmentDeadline() {
        return enrollmentDeadline;
    }

    public void setEnrollmentDeadline(LocalDateTime enrollmentDeadline) {
        this.enrollmentDeadline = enrollmentDeadline;
    }

    public CourseStatus getStatus() {
        return status;
    }

    public void setStatus(CourseStatus status) {
        this.status = status;
    }

    public java.math.BigDecimal getTuitionFee() {
        return tuitionFee;
    }

    public void setTuitionFee(java.math.BigDecimal tuitionFee) {
        this.tuitionFee = tuitionFee;
    }
}
