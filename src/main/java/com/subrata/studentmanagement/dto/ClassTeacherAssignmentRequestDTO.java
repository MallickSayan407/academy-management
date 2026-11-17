package com.subrata.studentmanagement.dto;
import jakarta.validation.constraints.Positive;
public record ClassTeacherAssignmentRequestDTO(
        @Positive(message = "Teacher ID must be positive")
        Long teacherId
) {
}