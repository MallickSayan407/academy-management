package com.subrata.studentmanagement.service.face;
import com.subrata.studentmanagement.entity.StaffAttendance;
import com.subrata.studentmanagement.entity.StaffFaceProfile;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.AttendanceConflictException;
import com.subrata.studentmanagement.exception.UserAccountNotFoundException;
import com.subrata.studentmanagement.repository.StaffAttendanceRepository;
import com.subrata.studentmanagement.repository.StaffFaceProfileRepository;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
@Service
public class StaffFaceAttendanceTransactionService {
    private final UserAccountRepository userAccountRepository;
    private final StaffFaceProfileRepository staffFaceProfileRepository;
    private final StaffAttendanceRepository staffAttendanceRepository;
    public StaffFaceAttendanceTransactionService(
            UserAccountRepository userAccountRepository,
            StaffFaceProfileRepository staffFaceProfileRepository,
            StaffAttendanceRepository staffAttendanceRepository
    ) {
        this.userAccountRepository = userAccountRepository;
        this.staffFaceProfileRepository = staffFaceProfileRepository;
        this.staffAttendanceRepository = staffAttendanceRepository;
    }
    @Transactional
    public AttendanceScanResult recordSuccessfulScan(Long userAccountId) {
        if (userAccountId == null || userAccountId <= 0) {
            throw new IllegalArgumentException(
                    "A valid staff account is required."
            );
        }
        UserAccount account = userAccountRepository
                .findByIdForUpdate(userAccountId)
                .orElseThrow(() ->
                        new UserAccountNotFoundException(
                                "Authenticated account was not found."
                        )
                );
        StaffFaceEnrollmentValidator.validateEligibleAccount(account);
        StaffFaceProfile profile = staffFaceProfileRepository
                .findByUserAccount_Id(account.getId())
                .orElseThrow(() ->
                        new AttendanceConflictException(
                                "Face enrollment is required before attendance scanning."
                        )
                );
        if (!profile.isActive()) {
            throw new AttendanceConflictException(
                    "The staff face enrollment is inactive."
            );
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        StaffAttendance attendance = staffAttendanceRepository
                .findByUserAccountAndDateForUpdate(account.getId(), today)
                .orElse(null);
        if (attendance == null) {
            attendance = new StaffAttendance();
            attendance.setUserAccount(account);
            attendance.setAttendanceDate(today);
            attendance.setCheckInAt(now);
            StaffAttendance saved =
                    staffAttendanceRepository.saveAndFlush(attendance);
            return toResult("CHECKED_IN", saved);
        }
        if (attendance.getCheckOutAt() == null) {
            attendance.setCheckOutAt(now);
            StaffAttendance saved =
                    staffAttendanceRepository.saveAndFlush(attendance);
            return toResult("CHECKED_OUT", saved);
        }
        return toResult("ALREADY_COMPLETED", attendance);
    }
    private AttendanceScanResult toResult(
            String action,
            StaffAttendance attendance
    ) {
        return new AttendanceScanResult(
                action,
                attendance.getAttendanceDate(),
                attendance.getCheckInAt(),
                attendance.getCheckOutAt()
        );
    }
    public record AttendanceScanResult(
            String action,
            LocalDate attendanceDate,
            LocalDateTime checkInAt,
            LocalDateTime checkOutAt
    ) {
    }
}
