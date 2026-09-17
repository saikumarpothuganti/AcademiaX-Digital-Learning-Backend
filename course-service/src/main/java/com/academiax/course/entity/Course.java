package com.academiax.course.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "courses")
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "course_code", nullable = false, unique = true)
    private String courseCode;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "instructor_username", nullable = false)
    private String instructorUsername;

    @Column(name = "capacity", nullable = false)
    private Integer capacity;

    @Column(name = "available_seats", nullable = false)
    private Integer availableSeats;

    @Column(name = "enrollment_deadline", nullable = false)
    private LocalDateTime enrollmentDeadline;

    @Column(name = "tuition_fee", nullable = false, precision = 38, scale = 2)
    private java.math.BigDecimal tuitionFee = new java.math.BigDecimal("500.00");

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private CourseStatus status = CourseStatus.ACTIVE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public Course() {
    }

    public Course(Long id, String courseCode, String title, String description, String instructorUsername, Integer capacity, LocalDateTime enrollmentDeadline, CourseStatus status) {
        this.id = id;
        this.courseCode = courseCode;
        this.title = title;
        this.description = description;
        this.instructorUsername = instructorUsername;
        this.capacity = capacity;
        this.availableSeats = capacity;
        this.enrollmentDeadline = enrollmentDeadline;
        this.status = status != null ? status : CourseStatus.ACTIVE;
        this.tuitionFee = new java.math.BigDecimal("500.00");
    }

    public Course(Long id, String courseCode, String title, String description, String instructorUsername, Integer capacity, Integer availableSeats, LocalDateTime enrollmentDeadline, CourseStatus status) {
        this.id = id;
        this.courseCode = courseCode;
        this.title = title;
        this.description = description;
        this.instructorUsername = instructorUsername;
        this.capacity = capacity;
        this.availableSeats = availableSeats != null ? availableSeats : capacity;
        this.enrollmentDeadline = enrollmentDeadline;
        this.status = status != null ? status : CourseStatus.ACTIVE;
        this.tuitionFee = new java.math.BigDecimal("500.00");
    }

    public Course(Long id, String courseCode, String title, String description, String instructorUsername, Integer capacity, Integer availableSeats, LocalDateTime enrollmentDeadline, CourseStatus status, java.math.BigDecimal tuitionFee) {
        this.id = id;
        this.courseCode = courseCode;
        this.title = title;
        this.description = description;
        this.instructorUsername = instructorUsername;
        this.capacity = capacity;
        this.availableSeats = availableSeats != null ? availableSeats : capacity;
        this.enrollmentDeadline = enrollmentDeadline;
        this.status = status != null ? status : CourseStatus.ACTIVE;
        this.tuitionFee = tuitionFee != null ? tuitionFee : new java.math.BigDecimal("500.00");
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.status == null) {
            this.status = CourseStatus.ACTIVE;
        }
        if (this.availableSeats == null) {
            this.availableSeats = this.capacity;
        }
        if (this.tuitionFee == null) {
            this.tuitionFee = new java.math.BigDecimal("500.00");
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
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

    public java.math.BigDecimal getTuitionFee() {
        return tuitionFee;
    }

    public void setTuitionFee(java.math.BigDecimal tuitionFee) {
        this.tuitionFee = tuitionFee;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
