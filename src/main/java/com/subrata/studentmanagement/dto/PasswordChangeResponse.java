package com.subrata.studentmanagement.dto;

public record PasswordChangeResponse(
        String message,
        boolean passwordChangeRequired
) {
}