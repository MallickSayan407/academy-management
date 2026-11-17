package com.subrata.studentmanagement.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public record DepartmentRequestDTO(
        @NotBlank(message = "Department code is required")
        @Size(
                min = 2,
                max = 255,
                message = "Department code must contain between 2 and 255 characters"
        )
        String departmentCode,
        @Size(
                max = 150,
                message = "Department name cannot exceed 150 characters"
        )
        String departmentName
) {
}
