package com.academiax.auth.controller;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping
public class TestController {

    @GetMapping("/student/test")
    public ResponseEntity<Map<String, String>> studentTest() {
        return ResponseEntity.ok(Map.of(
                "message", "Student access granted",
                "role", "STUDENT"
        ));
    }

    @GetMapping("/instructor/test")
    public ResponseEntity<Map<String, String>> instructorTest() {
        return ResponseEntity.ok(Map.of(
                "message", "Instructor access granted",
                "role", "INSTRUCTOR"
        ));
    }

    @GetMapping("/admin/test")
    public ResponseEntity<Map<String, String>> adminTest() {
        return ResponseEntity.ok(Map.of(
                "message", "Admin access granted",
                "role", "ADMIN"
        ));
    }
}
