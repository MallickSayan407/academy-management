package com.subrata.studentmanagement.dto;
import java.time.LocalDateTime;
public record SubjectResponseDTO(
        Long id,
        String subjectCode,
        String subjectName,
        String description,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}