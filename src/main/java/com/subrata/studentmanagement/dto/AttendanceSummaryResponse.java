package com.subrata.studentmanagement.dto;

import java.math.BigDecimal;

public record AttendanceSummaryResponse(
        Long studentId,
        long totalRecords,
        long present,
        long absent,
        long late,
        long leave,
        BigDecimal attendancePercentage
) {
}