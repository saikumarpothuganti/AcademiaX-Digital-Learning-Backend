package com.academiax.course.repository;

import com.academiax.course.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CourseRepository extends JpaRepository<Course, Long> {

    Optional<Course> findByCourseCode(String courseCode);

    boolean existsByCourseCode(String courseCode);

    List<Course> findByInstructorUsername(String instructorUsername);

    @Modifying
    @Query("UPDATE Course c SET c.availableSeats = c.availableSeats - 1 WHERE c.id = :id AND c.availableSeats > 0 AND c.status = :status AND c.enrollmentDeadline > :now")
    int reserveSeatAtomically(@Param("id") Long id, @Param("status") com.academiax.course.entity.CourseStatus status, @Param("now") LocalDateTime now);

    @Modifying
    @Query("UPDATE Course c SET c.availableSeats = c.availableSeats + 1 WHERE c.id = :id AND c.availableSeats < c.capacity")
    int releaseSeatAtomically(@Param("id") Long id);
}
