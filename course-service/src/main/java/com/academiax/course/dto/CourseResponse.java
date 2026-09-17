package com.academiax.course.dto;

import com.academiax.course.entity.Course;
import com.academiax.course.entity.CourseStatus;
import java.time.LocalDateTime;

public class CourseResponse {

    private Long id;
    private String courseCode;
    private String title;
    private String description;
    private String instructorUsername;
    private Integer capacity;
    private Integer availableSeats;
    private LocalDateTime enrollmentDeadline;
    private java.math.BigDecimal tuitionFee;
    private CourseStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public CourseResponse() {
    }

    public CourseResponse(Long id, String courseCode, String title, String description, String instructorUsername, Integer capacity, Integer availableSeats, LocalDateTime enrollmentDeadline, CourseStatus status, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this(id, courseCode, title, description, instructorUsername, capacity, availableSeats, enrollmentDeadline, new java.math.BigDecimal("500.00"), status, createdAt, updatedAt);
    }

    public CourseResponse(Long id, String courseCode, String title, String description, String instructorUsername, Integer capacity, Integer availableSeats, LocalDateTime enrollmentDeadline, java.math.BigDecimal tuitionFee, CourseStatus status, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.courseCode = courseCode;
        this.title = title;
        this.description = description;
        this.instructorUsername = instructorUsername;
        this.capacity = capacity;
        this.availableSeats = availableSeats;
        this.enrollmentDeadline = enrollmentDeadline;
        this.tuitionFee = tuitionFee != null ? tuitionFee : new java.math.BigDecimal("500.00");
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static CourseResponse fromEntity(Course course) {
        return new CourseResponse(
                course.getId(),
                course.getCourseCode(),
                course.getTitle(),
                course.getDescription(),
                course.getInstructorUsername(),
                course.getCapacity(),
                course.getAvailableSeats(),
                course.getEnrollmentDeadline(),
                course.getTuitionFee(),
                course.getStatus(),
                course.getCreatedAt(),
                course.getUpdatedAt()
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getInstructorUsername() {
        return instructorUsername;
    }

    public void setInstructorUsername(String instructorUsername) {
        this.instructorUsername = instructorUsername;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }

    public Integer getAvailableSeats() {
        return availableSeats;
    }

    public void setAvailableSeats(Integer availableSeats) {
        this.availableSeats = availableSeats;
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

    public CourseStatus getStatus() {
        return status;
    }

    public void setStatus(CourseStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
