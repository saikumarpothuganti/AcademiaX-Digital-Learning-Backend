package com.academiax.course.service;

import com.academiax.course.dto.CourseResponse;
import com.academiax.course.dto.CreateCourseRequest;
import com.academiax.course.dto.UpdateCourseRequest;
import org.springframework.security.core.GrantedAuthority;

import java.util.Collection;
import java.util.List;

public interface CourseService {

    CourseResponse createCourse(CreateCourseRequest request, String authenticatedUsername);

    List<CourseResponse> getAllCourses();

    CourseResponse getCourseById(Long id);

    CourseResponse updateCourse(Long id, UpdateCourseRequest request, String authenticatedUsername, Collection<? extends GrantedAuthority> authorities);

    void deleteCourse(Long id, String authenticatedUsername, Collection<? extends GrantedAuthority> authorities);

    List<CourseResponse> getCoursesByInstructor(String targetUsername, String authenticatedUsername, Collection<? extends GrantedAuthority> authorities);

    boolean reserveSeat(Long id);

    boolean releaseSeat(Long id);
}
