package com.subrata.studentmanagement.exception;
public class AccountLinkConflictException extends RuntimeException {
    public AccountLinkConflictException(String message) {
        super(message);
    }
}