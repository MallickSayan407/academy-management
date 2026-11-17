package com.subrata.studentmanagement.dto;
import com.subrata.studentmanagement.entity.AcademicProgressionResult;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
public record StudentAcademicProgressionRequestDTO(
        @NotNull(message = "Enrollment ID is required")
        @Positive(message = "Enrollment ID must be positive")
        Long enrollmentId,
        @NotNull(message = "Progression result is required")
        AcademicProgressionResult result,
        LocalDate resultDate,
        @Size(max = 1000, message = "Remarks cannot exceed 1000 characters")
        String remarks
) {
}