package com.subrata.studentmanagement.dto;
import java.time.LocalDateTime;
public record AcademicGroupSubjectResponseDTO(
        Long id,
        Long academicGroupId,
        String departmentCode,
        Integer semesterNumber,
        Long subjectId,
        String subjectCode,
        String subjectName,
        Long teacherId,
        String teacherName,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}