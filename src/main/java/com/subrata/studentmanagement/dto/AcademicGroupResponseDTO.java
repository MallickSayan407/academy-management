package com.subrata.studentmanagement.dto;
public record AcademicGroupResponseDTO(
        Long id,
        Long departmentId,
        String departmentCode,
        String departmentName,
        Long semesterId,
        Integer semesterNumber,
        String semesterName,
        Long classTeacherId,
        String classTeacherName,
        String classTeacherEmail,
        boolean active
) {
}