package com.subrata.studentmanagement.dto;
import com.subrata.studentmanagement.entity.AttendanceStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;
public record AttendanceResponse(
        Long id,
        Long studentId,
        String studentName,
        Long enrollmentId,
        Long academicGroupId,
        LocalDate attendanceDate,
        AttendanceStatus status,
        String remarks,
        String recordedBy,
        LocalDateTime recordedAt
) {
}
