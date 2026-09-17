package com.academiax.enrollment.client;

import com.academiax.enrollment.dto.CourseDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

@FeignClient(name = "course-service")
public interface CourseClient {

    @GetMapping("/{id}")
    CourseDto getCourseById(@PathVariable("id") Long id);

    @PostMapping("/{id}/reserve-seat")
    ResponseEntity<Void> reserveSeat(@PathVariable("id") Long id);

    @PostMapping("/{id}/release-seat")
    ResponseEntity<Void> releaseSeat(@PathVariable("id") Long id);
}
