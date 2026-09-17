package com.academiax.enrollment.repository;

import com.academiax.enrollment.entity.Enrollment;
import com.academiax.enrollment.entity.EnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    List<Enrollment> findByStudentUsername(String studentUsername);

    Optional<Enrollment> findByStudentUsernameAndCourseId(String studentUsername, Long courseId);

    boolean existsByStudentUsernameAndCourseIdAndStatus(String studentUsername, Long courseId, EnrollmentStatus status);

    Optional<Enrollment> findByIdAndStudentUsername(Long id, String studentUsername);
}
