package com.subrata.studentmanagement.dto;
import java.time.LocalDate;
public record AcademicSessionResponseDTO(
        Long id,
        String sessionName,
        LocalDate startDate,
        LocalDate endDate,
        boolean active
) {
}