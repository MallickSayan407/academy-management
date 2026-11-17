package com.subrata.studentmanagement.dto;
import com.subrata.studentmanagement.entity.AcademicProgressionResult;
import java.time.LocalDate;
import java.time.LocalDateTime;
public record StudentAcademicProgressionResponseDTO(
        Long id,
        Long enrollmentId,
        Long studentId,
        String studentName,
        String studentEmail,
        Long academicGroupId,
        String departmentCode,
        String departmentName,
        Integer semesterNumber,
        String semesterName,
        LocalDate enrollmentDate,
        AcademicProgressionResult result,
        LocalDate resultDate,
        String remarks,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}