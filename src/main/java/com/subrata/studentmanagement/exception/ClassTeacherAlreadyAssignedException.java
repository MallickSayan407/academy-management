package com.subrata.studentmanagement.exception;
public class ClassTeacherAlreadyAssignedException extends RuntimeException {
    public ClassTeacherAlreadyAssignedException(String message) {
        super(message);
    }
}