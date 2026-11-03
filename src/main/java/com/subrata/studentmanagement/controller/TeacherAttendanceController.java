package com.subrata.studentmanagement.controller;

import com.subrata.studentmanagement.dto.AttendanceRequest;
import com.subrata.studentmanagement.dto.AttendanceResponse;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.service.AttendanceService;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/teacher/attendance")
public class TeacherAttendanceController {

    private final AttendanceService attendanceService;

    public TeacherAttendanceController(
            AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @PostMapping
    public AttendanceResponse recordAttendance(
            @Valid @RequestBody AttendanceRequest request,
            Authentication authentication) {

        return attendanceService.recordAttendance(
                request,
                authentication.getName(),
                Role.TEACHER);
    }

    @GetMapping
    public List<AttendanceResponse> getAttendance(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate) {

        if (startDate == null && endDate == null) {
            return attendanceService.getAllAttendance();
        }

        return attendanceService.getAttendanceByDateRange(
                startDate, endDate);
    }
}