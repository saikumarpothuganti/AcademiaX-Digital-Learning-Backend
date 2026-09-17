package com.academiax.enrollment.dto;

import jakarta.validation.constraints.NotNull;

public class CreateEnrollmentRequest {

    @NotNull(message = "Course ID is required")
    private Long courseId;

    public CreateEnrollmentRequest() {
    }

    public CreateEnrollmentRequest(Long courseId) {
        this.courseId = courseId;
    }

    public Long getCourseId() {
        return courseId;
    }

    public void setCourseId(Long courseId) {
        this.courseId = courseId;
    }
}
