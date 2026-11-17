package com.subrata.studentmanagement.exception;
public class AcademicSessionAlreadyExistsException extends RuntimeException {
    public AcademicSessionAlreadyExistsException(String message) {
        super(message);
    }
}