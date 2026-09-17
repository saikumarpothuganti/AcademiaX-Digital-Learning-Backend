package com.academiax.course.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public class CreateCourseRequest {

    @NotBlank(message = "Course code is required")
    private String courseCode;

    @NotBlank(message = "Title is required")
    private String title;

    private String description;

    @NotNull(message = "Capacity is required")
    @Min(value = 1, message = "Capacity must be greater than 0")
    private Integer capacity;

    @NotNull(message = "Enrollment deadline is required")
    private LocalDateTime enrollmentDeadline;

    private java.math.BigDecimal tuitionFee;

    public CreateCourseRequest() {
    }

    public CreateCourseRequest(String courseCode, String title, String description, Integer capacity, LocalDateTime enrollmentDeadline) {
        this(courseCode, title, description, capacity, enrollmentDeadline, null);
    }

    public CreateCourseRequest(String courseCode, String title, String description, Integer capacity, LocalDateTime enrollmentDeadline, java.math.BigDecimal tuitionFee) {
        this.courseCode = courseCode;
        this.title = title;
        this.description = description;
        this.capacity = capacity;
        this.enrollmentDeadline = enrollmentDeadline;
        this.tuitionFee = tuitionFee;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public void setCourseCode(String courseCode) {
        this.courseCode = courseCode;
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

    public java.math.BigDecimal getTuitionFee() {
        return tuitionFee;
    }

    public void setTuitionFee(java.math.BigDecimal tuitionFee) {
        this.tuitionFee = tuitionFee;
    }
}
