package com.subrata.studentmanagement.repository;
import com.subrata.studentmanagement.entity.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
public interface AttendanceRepository
        extends JpaRepository<Attendance, Long> {
    boolean existsByStudent_IdAndAttendanceDate(
            Long studentId,
            LocalDate attendanceDate
    );
    boolean existsByStudent_IdAndAttendanceDateAndIdNot(
            Long studentId,
            LocalDate attendanceDate,
            Long attendanceId
    );    boolean existsByStudentEnrollment_IdAndAttendanceDate(
            Long enrollmentId,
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
    List<Attendance> findByStudentEnrollment_AcademicGroup_IdOrderByAttendanceDateDesc(
            Long academicGroupId
    );
    List<Attendance> findByStudentEnrollment_AcademicGroup_IdAndAttendanceDateBetweenOrderByAttendanceDateDesc(
            Long academicGroupId,
            LocalDate startDate,
            LocalDate endDate
    );
    Optional<Attendance> findByIdAndStudentEnrollment_AcademicGroup_Id(
            Long attendanceId,
            Long academicGroupId
    );
    List<Attendance> findByStudentEnrollment_IdOrderByAttendanceDateDesc(
            Long enrollmentId
    );
}
