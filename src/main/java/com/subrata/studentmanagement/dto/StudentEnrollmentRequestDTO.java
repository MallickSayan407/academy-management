package com.subrata.studentmanagement.dto;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
public record StudentEnrollmentRequestDTO(
        @NotNull(message = "Student ID is required")
        @Positive(message = "Student ID must be positive")
        Long studentId,
        @NotNull(message = "Academic group ID is required")
        @Positive(message = "Academic group ID must be positive")
        Long academicGroupId,
        @NotNull(message = "Enrollment date is required")
        LocalDate enrollmentDate
) {
}