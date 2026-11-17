package com.subrata.studentmanagement.dto;
import com.subrata.studentmanagement.entity.StudentEnrollmentStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;
public record StudentEnrollmentResponseDTO(
        Long id,
        Long studentId,
        String studentName,
        String studentEmail,
        Long academicGroupId,
        String departmentCode,
        String departmentName,
        Integer semesterNumber,
        String semesterName,
        LocalDate enrollmentDate,
        StudentEnrollmentStatus status,
        LocalDateTime createdAt
) {
}