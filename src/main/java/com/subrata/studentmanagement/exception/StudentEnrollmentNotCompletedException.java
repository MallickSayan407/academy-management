package com.subrata.studentmanagement.exception;
public class StudentEnrollmentNotCompletedException
        extends RuntimeException {
    public StudentEnrollmentNotCompletedException(String message) {
        super(message);
    }
}