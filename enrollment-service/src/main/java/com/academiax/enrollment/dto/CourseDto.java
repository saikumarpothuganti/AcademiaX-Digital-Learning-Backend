package com.academiax.enrollment.dto;

import java.time.LocalDateTime;

public class CourseDto {

    private Long id;
    private String courseCode;
    private String title;
    private String description;
    private String instructorUsername;
    private Integer capacity;
    private Integer availableSeats;
    private LocalDateTime enrollmentDeadline;
    private java.math.BigDecimal tuitionFee;
    private String status;

    public CourseDto() {
    }

    public CourseDto(Long id, String courseCode, String title, String description, String instructorUsername, Integer capacity, Integer availableSeats, LocalDateTime enrollmentDeadline, String status) {
        this(id, courseCode, title, description, instructorUsername, capacity, availableSeats, enrollmentDeadline, status, new java.math.BigDecimal("500.00"));
    }

    public CourseDto(Long id, String courseCode, String title, String description, String instructorUsername, Integer capacity, Integer availableSeats, LocalDateTime enrollmentDeadline, String status, java.math.BigDecimal tuitionFee) {
        this.id = id;
        this.courseCode = courseCode;
        this.title = title;
        this.description = description;
        this.instructorUsername = instructorUsername;
        this.capacity = capacity;
        this.availableSeats = availableSeats;
        this.enrollmentDeadline = enrollmentDeadline;
        this.status = status;
        this.tuitionFee = tuitionFee != null ? tuitionFee : new java.math.BigDecimal("500.00");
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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
