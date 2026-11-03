package com.subrata.studentmanagement.dto;

import com.subrata.studentmanagement.entity.AttendanceStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record AttendanceRequest(

        @NotNull(message = "Student ID is required")
        @Positive(message = "Student ID must be positive")
        Long studentId,

        @NotNull(message = "Attendance date is required")
        LocalDate attendanceDate,

        @NotNull(message = "Attendance status is required")
        AttendanceStatus status,

        @Size(max = 500, message = "Remarks cannot exceed 500 characters")
        String remarks

) {
}