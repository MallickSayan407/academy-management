package com.subrata.studentmanagement.dto;
import com.subrata.studentmanagement.entity.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
public record CreateUserAccountRequest(
        @NotBlank(message = "Login ID is required")
        @Size(max = 50, message = "Login ID cannot exceed 50 characters")
        @Pattern(
                regexp = "^[st][A-Za-z0-9_-]{2,49}$",
                message = "Login ID must start with s or t and contain 3-50 valid characters"
        )
        String loginId,
        @NotBlank(message = "Password is required")
        @Size(min = 12, max = 72,
                message = "Password must contain 12-72 characters")
        String password,
        @NotNull(message = "Role is required")
        Role role,
        @Positive(message = "Student ID must be positive")
        Long studentId
) {
}