package com.academiax.course.controller;

import com.academiax.course.dto.CourseResponse;
import com.academiax.course.dto.CreateCourseRequest;
import com.academiax.course.dto.UpdateCourseRequest;
import com.academiax.course.service.CourseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    @GetMapping({"", "/"})
    public ResponseEntity<List<CourseResponse>> getAllCourses() {
        List<CourseResponse> courses = courseService.getAllCourses();
        return ResponseEntity.ok(courses);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CourseResponse> getCourseById(@PathVariable("id") Long id) {
        CourseResponse course = courseService.getCourseById(id);
        return ResponseEntity.ok(course);
    }

    @PostMapping({"", "/"})
    public ResponseEntity<CourseResponse> createCourse(@Valid @RequestBody CreateCourseRequest request, Authentication authentication) {
        String username = authentication != null ? authentication.getName() : "anonymous";
        CourseResponse response = courseService.createCourse(request, username);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<CourseResponse> updateCourse(@PathVariable("id") Long id,
                                                        @Valid @RequestBody UpdateCourseRequest request,
                                                        Authentication authentication) {
        String username = authentication != null ? authentication.getName() : "anonymous";
        var authorities = authentication != null ? authentication.getAuthorities() : List.<org.springframework.security.core.GrantedAuthority>of();
        CourseResponse response = courseService.updateCourse(id, request, username, authorities);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCourse(@PathVariable("id") Long id, Authentication authentication) {
        String username = authentication != null ? authentication.getName() : "anonymous";
        var authorities = authentication != null ? authentication.getAuthorities() : List.<org.springframework.security.core.GrantedAuthority>of();
        courseService.deleteCourse(id, username, authorities);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/instructor/{username}")
    public ResponseEntity<List<CourseResponse>> getCoursesByInstructor(@PathVariable("username") String username, Authentication authentication) {
        String authUsername = authentication != null ? authentication.getName() : "anonymous";
        var authorities = authentication != null ? authentication.getAuthorities() : List.<org.springframework.security.core.GrantedAuthority>of();
        List<CourseResponse> courses = courseService.getCoursesByInstructor(username, authUsername, authorities);
        return ResponseEntity.ok(courses);
    }

    @PostMapping("/{id}/reserve-seat")
    public ResponseEntity<Void> reserveSeat(@PathVariable("id") Long id) {
        boolean success = courseService.reserveSeat(id);
        if (success) {
            return ResponseEntity.ok().build();
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }

    @PostMapping("/{id}/release-seat")
    public ResponseEntity<Void> releaseSeat(@PathVariable("id") Long id) {
        boolean success = courseService.releaseSeat(id);
        if (success) {
            return ResponseEntity.ok().build();
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }
}
