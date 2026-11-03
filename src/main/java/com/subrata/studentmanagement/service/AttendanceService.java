package com.subrata.studentmanagement.service;

import com.subrata.studentmanagement.dto.AttendanceRequest;
import com.subrata.studentmanagement.dto.AttendanceResponse;
import com.subrata.studentmanagement.dto.AttendanceSummaryResponse;
import com.subrata.studentmanagement.entity.Attendance;
import com.subrata.studentmanagement.entity.AttendanceStatus;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.Student;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.AccountRoleException;
import com.subrata.studentmanagement.exception.StudentNotFoundException;
import com.subrata.studentmanagement.exception.UserAccountNotFoundException;
import com.subrata.studentmanagement.repository.AttendanceRepository;
import com.subrata.studentmanagement.repository.StudentRepository;
import com.subrata.studentmanagement.repository.UserAccountRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final StudentRepository studentRepository;
    private final UserAccountRepository userAccountRepository;

    public AttendanceService(
            AttendanceRepository attendanceRepository,
            StudentRepository studentRepository,
            UserAccountRepository userAccountRepository) {
        this.attendanceRepository = attendanceRepository;
        this.studentRepository = studentRepository;
        this.userAccountRepository = userAccountRepository;
    }

    @Transactional
    public AttendanceResponse recordAttendance(
            AttendanceRequest request,
            String recordedBy,
            Role actorRole) {

        if (actorRole != Role.ADMIN && actorRole != Role.TEACHER) {
            throw new AccountRoleException(
                    "Only ADMIN or TEACHER accounts can record attendance");
        }

        if (request.attendanceDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Attendance cannot be recorded for a future date");
        }

        Student student = studentRepository.findById(request.studentId())
                .orElseThrow(() ->
                        new StudentNotFoundException(
                                "Student not found with ID: "
                                        + request.studentId()));

        if (attendanceRepository.existsByStudent_IdAndAttendanceDate(
                student.getId(), request.attendanceDate())) {
            throw new IllegalArgumentException(
                    "Attendance already exists for this student and date");
        }

        Attendance attendance = new Attendance();
        attendance.setStudent(student);
        attendance.setAttendanceDate(request.attendanceDate());
        attendance.setStatus(request.status());
        attendance.setRemarks(normalizeRemarks(request.remarks()));
        attendance.setRecordedBy(recordedBy);

        try {
            return toResponse(attendanceRepository.saveAndFlush(attendance));
        } catch (DataIntegrityViolationException ex) {
            throw new IllegalArgumentException(
                    "Attendance already exists for this student and date");
        }
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> getAllAttendance() {
        return attendanceRepository.findAllByOrderByAttendanceDateDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> getAttendanceByDateRange(
            LocalDate startDate,
            LocalDate endDate) {

        validateDateRange(startDate, endDate);

        return attendanceRepository
                .findByAttendanceDateBetweenOrderByAttendanceDateDesc(
                        startDate, endDate)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> getStudentAttendance(
            String loginId,
            LocalDate startDate,
            LocalDate endDate) {

        UserAccount account = userAccountRepository
                .findByLoginIdAndRole(loginId, Role.STUDENT)
                .orElseThrow(() ->
                        new AccountRoleException(
                                "A STUDENT account is required"));

        Student student = account.getStudent();

        if (student == null) {
            throw new StudentNotFoundException(
                    "No student profile is linked to this account");
        }

        if (startDate == null && endDate == null) {
            return attendanceRepository
                    .findByStudent_IdOrderByAttendanceDateDesc(student.getId())
                    .stream()
                    .map(this::toResponse)
                    .toList();
        }

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Both startDate and endDate must be provided");
        }

        validateDateRange(startDate, endDate);

        return attendanceRepository
                .findByStudent_IdAndAttendanceDateBetweenOrderByAttendanceDateDesc(
                        student.getId(), startDate, endDate)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AttendanceSummaryResponse getStudentSummary(String loginId) {
        UserAccount account = userAccountRepository
                .findByLoginIdAndRole(loginId, Role.STUDENT)
                .orElseThrow(() ->
                        new AccountRoleException(
                                "A STUDENT account is required"));

        Student student = account.getStudent();

        if (student == null) {
            throw new StudentNotFoundException(
                    "No student profile is linked to this account");
        }

        List<Attendance> records =
                attendanceRepository.findByStudent_IdOrderByAttendanceDateDesc(
                        student.getId());

        Map<AttendanceStatus, Long> counts =
                new EnumMap<>(AttendanceStatus.class);

        for (AttendanceStatus status : AttendanceStatus.values()) {
            counts.put(status, 0L);
        }

        for (Attendance record : records) {
            counts.merge(record.getStatus(), 1L, Long::sum);
        }

        long total = records.size();
        long present = counts.get(AttendanceStatus.PRESENT);
        long late = counts.get(AttendanceStatus.LATE);

        BigDecimal percentage = total == 0
                ? BigDecimal.ZERO.setScale(2)
                : BigDecimal.valueOf(present + late)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(total), 2,
                                RoundingMode.HALF_UP);

        return new AttendanceSummaryResponse(
                student.getId(),
                total,
                present,
                counts.get(AttendanceStatus.ABSENT),
                late,
                counts.get(AttendanceStatus.LEAVE),
                percentage);
    }

    private void validateDateRange(
            LocalDate startDate,
            LocalDate endDate) {

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Start date and end date are required");
        }

        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException(
                    "Start date cannot be after end date");
        }
    }

    private String normalizeRemarks(String remarks) {
        if (remarks == null || remarks.isBlank()) {
            return null;
        }

        return remarks.trim();
    }

    private AttendanceResponse toResponse(Attendance attendance) {
        return new AttendanceResponse(
                attendance.getId(),
                attendance.getStudent().getId(),
                attendance.getStudent().getName(),
                attendance.getAttendanceDate(),
                attendance.getStatus(),
                attendance.getRemarks(),
                attendance.getRecordedBy(),
                attendance.getRecordedAt());
    }
}