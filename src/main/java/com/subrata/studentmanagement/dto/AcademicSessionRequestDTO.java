package com.subrata.studentmanagement.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
public record AcademicSessionRequestDTO(
        @NotBlank(message = "Academic session name is required")
        @Size(
                max = 20,
                message = "Academic session name cannot exceed 20 characters"
        )
        String sessionName,
        @NotNull(message = "Session start date is required")
        LocalDate startDate,
        @NotNull(message = "Session end date is required")
        LocalDate endDate
) {
}