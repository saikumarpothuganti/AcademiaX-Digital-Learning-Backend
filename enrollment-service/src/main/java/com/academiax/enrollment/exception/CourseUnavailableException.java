package com.academiax.enrollment.exception;

public class CourseUnavailableException extends RuntimeException {
    public CourseUnavailableException(String message) {
        super(message);
    }
}
