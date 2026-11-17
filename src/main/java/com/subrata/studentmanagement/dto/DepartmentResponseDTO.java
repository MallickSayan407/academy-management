package com.subrata.studentmanagement.dto;
public record DepartmentResponseDTO(
        Long id,
        String departmentCode,
        String departmentName,
        boolean active
) {
}
