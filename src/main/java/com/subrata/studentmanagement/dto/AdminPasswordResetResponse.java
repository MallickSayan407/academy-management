package com.subrata.studentmanagement.dto;

public record AdminPasswordResetResponse(
        String loginId,
        String temporaryPassword,
        boolean passwordChangeRequired
) {
}