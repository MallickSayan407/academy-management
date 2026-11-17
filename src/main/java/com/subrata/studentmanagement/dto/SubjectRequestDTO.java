package com.subrata.studentmanagement.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public record SubjectRequestDTO(
        @NotBlank(message = "Subject code is required")
        @Size(max = 30, message = "Subject code cannot exceed 30 characters")
        String subjectCode,
        @NotBlank(message = "Subject name is required")
        @Size(max = 150, message = "Subject name cannot exceed 150 characters")
        String subjectName,
        String description
) {}