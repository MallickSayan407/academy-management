package com.subrata.studentmanagement.repository;

import com.subrata.studentmanagement.entity.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface AttendanceRepository
        extends JpaRepository<Attendance, Long> {

    boolean existsByStudent_IdAndAttendanceDate(
            Long studentId,
            LocalDate attendanceDate
    );

    List<Attendance> findByStudent_IdOrderByAttendanceDateDesc(
            Long studentId
    );

    List<Attendance> findByStudent_IdAndAttendanceDateBetweenOrderByAttendanceDateDesc(
            Long studentId,
            LocalDate startDate,
            LocalDate endDate
    );

    List<Attendance> findAllByOrderByAttendanceDateDesc();

    List<Attendance> findByAttendanceDateBetweenOrderByAttendanceDateDesc(
            LocalDate startDate,
            LocalDate endDate
    );

    List<Attendance> findByStudent_IdAndAttendanceDateBetween(
            Long studentId,
            LocalDate startDate,
            LocalDate endDate
    );
}