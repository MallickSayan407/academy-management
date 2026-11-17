package com.subrata.studentmanagement.exception;
public class StudentAcademicProgressionAlreadyExistsException
        extends RuntimeException {
    public StudentAcademicProgressionAlreadyExistsException(String message) {
        super(message);
    }
}