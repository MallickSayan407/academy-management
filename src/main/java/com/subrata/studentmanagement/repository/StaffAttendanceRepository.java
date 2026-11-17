package com.subrata.studentmanagement.repository;
import com.subrata.studentmanagement.entity.StaffAttendance;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
public interface StaffAttendanceRepository
        extends JpaRepository<StaffAttendance, Long> {
    Optional<StaffAttendance> findByUserAccount_IdAndAttendanceDate(
            Long userAccountId,
            LocalDate attendanceDate
    );
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT attendance
            FROM StaffAttendance attendance
            WHERE attendance.userAccount.id = :userAccountId
              AND attendance.attendanceDate = :attendanceDate
            """)
    Optional<StaffAttendance> findByUserAccountAndDateForUpdate(
            @Param("userAccountId") Long userAccountId,
            @Param("attendanceDate") LocalDate attendanceDate
    );
    List<StaffAttendance> findAllByUserAccount_IdOrderByAttendanceDateDesc(
            Long userAccountId
    );
    List<StaffAttendance> findAllByAttendanceDateOrderByCheckInAtAsc(
            LocalDate attendanceDate
    );
    List<StaffAttendance> findAllByAttendanceDateBetweenOrderByAttendanceDateDesc(
            LocalDate startDate,
            LocalDate endDate
    );
}