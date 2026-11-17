package com.subrata.studentmanagement.dto;
import java.time.LocalDate;
public record SemesterResponseDTO(
        Long id,
        Long academicSessionId,
        String academicSessionName,
        Integer semesterNumber,
        String semesterName,
        LocalDate startDate,
        LocalDate endDate,
        boolean active
) {
}