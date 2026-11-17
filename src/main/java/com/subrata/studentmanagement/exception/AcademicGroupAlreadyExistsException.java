package com.subrata.studentmanagement.exception;
public class AcademicGroupAlreadyExistsException extends RuntimeException {
    public AcademicGroupAlreadyExistsException(String message) {
        super(message);
    }
}