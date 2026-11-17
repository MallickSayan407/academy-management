package com.subrata.studentmanagement.exception;
public class SemesterAlreadyExistsException extends RuntimeException {
    public SemesterAlreadyExistsException(String message) {
        super(message);
    }
}