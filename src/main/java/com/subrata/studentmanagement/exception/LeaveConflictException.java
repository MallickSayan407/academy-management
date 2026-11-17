package com.subrata.studentmanagement.exception;
public class LeaveConflictException extends RuntimeException {
    public LeaveConflictException(String message) {
        super(message);
    }
}