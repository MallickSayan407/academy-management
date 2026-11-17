package com.subrata.studentmanagement.dto;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
public record AcademicGroupRequestDTO(
        @NotNull(message = "Department ID is required")
        @Positive(message = "Department ID must be positive")
        Long departmentId,
        @NotNull(message = "Semester ID is required")
        @Positive(message = "Semester ID must be positive")
        Long semesterId
) {
}