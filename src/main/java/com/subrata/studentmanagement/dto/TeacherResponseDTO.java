package com.subrata.studentmanagement.dto;
import java.time.LocalDate;
public record TeacherResponseDTO(
        Long id,
        String name,
        String email,
        String phone,
        String subject,
        String qualification,
        LocalDate joiningDate,
        String department,
        boolean active
) {
}