package com.subrata.studentmanagement.dto;
import com.subrata.studentmanagement.entity.LeaveRequestStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;
public record LeaveRequestResponse(
        Long id,
        Long studentId,
        String studentName,
        Long enrollmentId,
        Long academicGroupId,
        String departmentCode,
        String departmentName,
        Integer semesterNumber,
        String semesterName,
        LocalDate startDate,
        LocalDate endDate,
        String reason,
        LeaveRequestStatus status,
        Long reviewerTeacherId,
        String reviewerName,
        LocalDateTime reviewedAt,
        String reviewRemarks,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
