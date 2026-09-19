package com.academiax.course.service;

import com.academiax.course.dto.CourseResponse;
import com.academiax.course.dto.CreateCourseRequest;
import com.academiax.course.dto.UpdateCourseRequest;
import com.academiax.course.entity.Course;
import com.academiax.course.entity.CourseStatus;
import com.academiax.course.exception.CourseNotFoundException;
import com.academiax.course.exception.DuplicateCourseCodeException;
import com.academiax.course.repository.CourseRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class CourseServiceImpl implements CourseService {

    private final CourseRepository courseRepository;

    public CourseServiceImpl(CourseRepository courseRepository) {
        this.courseRepository = courseRepository;
    }

    @Override
    public CourseResponse createCourse(CreateCourseRequest request, String authenticatedUsername) {
        if (courseRepository.existsByCourseCode(request.getCourseCode())) {
            throw new DuplicateCourseCodeException("Course code " + request.getCourseCode() + " already exists");
        }

        if (request.getCapacity() == null || request.getCapacity() <= 0) {
            throw new IllegalArgumentException("Capacity must be greater than 0");
        }

        if (request.getEnrollmentDeadline() == null) {
            throw new IllegalArgumentException("Enrollment deadline is required");
        }

        Course course = new Course();
        course.setCourseCode(request.getCourseCode());
        course.setTitle(request.getTitle());
        course.setDescription(request.getDescription());
        course.setInstructorUsername(authenticatedUsername);
        course.setCapacity(request.getCapacity());
        course.setAvailableSeats(request.getCapacity());
        course.setEnrollmentDeadline(request.getEnrollmentDeadline());
        if (request.getTuitionFee() != null) {
            if (request.getTuitionFee().compareTo(java.math.BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Tuition fee must be greater than 0");
            }
            course.setTuitionFee(request.getTuitionFee());
        } else {
            course.setTuitionFee(new java.math.BigDecimal("500.00"));
        }
        course.setStatus(CourseStatus.ACTIVE);

        Course savedCourse = courseRepository.save(course);
        return CourseResponse.fromEntity(savedCourse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseResponse> getAllCourses() {
        return courseRepository.findAll().stream()
                .map(CourseResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public CourseResponse getCourseById(Long id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new CourseNotFoundException("Course with id " + id + " does not exist"));
        return CourseResponse.fromEntity(course);
    }

    @Override
    public CourseResponse updateCourse(Long id, UpdateCourseRequest request, String authenticatedUsername, Collection<? extends GrantedAuthority> authorities) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new CourseNotFoundException("Course with id " + id + " does not exist"));

        if (!isAdmin(authorities) && !course.getInstructorUsername().equalsIgnoreCase(authenticatedUsername)) {
            throw new AccessDeniedException("You do not have permission to update this course");
        }

        if (request.getCapacity() == null || request.getCapacity() <= 0) {
            throw new IllegalArgumentException("Capacity must be greater than 0");
        }

        if (request.getEnrollmentDeadline() == null) {
            throw new IllegalArgumentException("Enrollment deadline is required");
        }

        int capacityDiff = request.getCapacity() - course.getCapacity();
        int newAvailable = (course.getAvailableSeats() != null ? course.getAvailableSeats() : course.getCapacity()) + capacityDiff;
        if (newAvailable < 0) {
            throw new IllegalArgumentException("Capacity cannot be reduced below current enrollments");
        }

        course.setTitle(request.getTitle());
        course.setDescription(request.getDescription());
        course.setCapacity(request.getCapacity());
        course.setAvailableSeats(newAvailable);
        course.setEnrollmentDeadline(request.getEnrollmentDeadline());
        if (request.getTuitionFee() != null) {
            if (request.getTuitionFee().compareTo(java.math.BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Tuition fee must be greater than 0");
            }
            course.setTuitionFee(request.getTuitionFee());
        }
        if (request.getStatus() != null) {
            course.setStatus(request.getStatus());
        }

        Course updatedCourse = courseRepository.save(course);
        return CourseResponse.fromEntity(updatedCourse);
    }

    @Override
    public void deleteCourse(Long id, String authenticatedUsername, Collection<? extends GrantedAuthority> authorities) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new CourseNotFoundException("Course with id " + id + " does not exist"));

        if (!isAdmin(authorities) && !course.getInstructorUsername().equalsIgnoreCase(authenticatedUsername)) {
            throw new AccessDeniedException("You do not have permission to delete this course");
        }

        courseRepository.delete(course);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseResponse> getCoursesByInstructor(String targetUsername, String authenticatedUsername, Collection<? extends GrantedAuthority> authorities) {
        if (isStudent(authorities)) {
            throw new AccessDeniedException("Students are not allowed to access this endpoint");
        }

        if (!isAdmin(authorities) && !targetUsername.equalsIgnoreCase(authenticatedUsername)) {
            throw new AccessDeniedException("Instructors can only retrieve their own courses");
        }

        return courseRepository.findByInstructorUsername(targetUsername).stream()
                .map(CourseResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    public boolean reserveSeat(Long id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new CourseNotFoundException("Course with id " + id + " does not exist"));
        int updatedRows = courseRepository.reserveSeatAtomically(id, CourseStatus.ACTIVE, java.time.LocalDateTime.now());
        return updatedRows > 0;
    }

    @Override
    public boolean releaseSeat(Long id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new CourseNotFoundException("Course with id " + id + " does not exist"));
        int updatedRows = courseRepository.releaseSeatAtomically(id);
        return updatedRows > 0;
    }

    private boolean isAdmin(Collection<? extends GrantedAuthority> authorities) {
        return authorities.stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ADMIN"));
    }

    private boolean isStudent(Collection<? extends GrantedAuthority> authorities) {
        return authorities.stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_STUDENT") || a.getAuthority().equals("STUDENT"));
    }
}
