package com.subrata.studentmanagement.controller;

import com.subrata.studentmanagement.dto.AttendanceResponse;
import com.subrata.studentmanagement.dto.AttendanceSummaryResponse;
import com.subrata.studentmanagement.service.AttendanceService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/student/attendance")
public class StudentAttendanceController {

    private final AttendanceService attendanceService;

    public StudentAttendanceController(
            AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @GetMapping
    public List<AttendanceResponse> getMyAttendance(
            Authentication authentication,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate) {

        return attendanceService.getStudentAttendance(
                authentication.getName(),
                startDate,
                endDate);
    }

    @GetMapping("/summary")
    public AttendanceSummaryResponse getMyAttendanceSummary(
            Authentication authentication) {

        return attendanceService.getStudentSummary(
                authentication.getName());
    }
}