package com.subrata.studentmanagement.dto;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
public record SemesterRequestDTO(
        @NotNull(message = "Academic session ID is required")
        @Positive(message = "Academic session ID must be positive")
        Long academicSessionId,
        @NotNull(message = "Semester number is required")
        @Min(value = 1, message = "Semester number must be at least 1")
        Integer semesterNumber,
        @NotBlank(message = "Semester name is required")
        @Size(
                max = 50,
                message = "Semester name cannot exceed 50 characters"
        )
        String semesterName,
        @NotNull(message = "Semester start date is required")
        LocalDate startDate,
        @NotNull(message = "Semester end date is required")
        LocalDate endDate
) {
}