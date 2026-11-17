package com.subrata.studentmanagement.dto;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
public record AcademicGroupSubjectRequestDTO(
        @NotNull(message = "Academic group ID is required")
        @Positive(message = "Academic group ID must be positive")
        Long academicGroupId,
        @NotNull(message = "Subject ID is required")
        @Positive(message = "Subject ID must be positive")
        Long subjectId,
        @NotNull(message = "Teacher ID is required")
        @Positive(message = "Teacher ID must be positive")
        Long teacherId
) {}