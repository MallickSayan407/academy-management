package com.subrata.studentmanagement.exception;
public class AcademicSessionNotFoundException extends RuntimeException {
    public AcademicSessionNotFoundException(String message) {
        super(message);
    }
}