package com.subrata.studentmanagement.controller;

import com.subrata.studentmanagement.entity.StaffAttendance;
import com.subrata.studentmanagement.entity.StaffFaceProfile;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.UserAccountNotFoundException;
import com.subrata.studentmanagement.repository.StaffAttendanceRepository;
import com.subrata.studentmanagement.repository.StaffFaceProfileRepository;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Status + history for the signed-in staff member (ADMIN or TEACHER),
 * so the UI can show whether a face is enrolled and today's check-in/out.
 */
@RestController
@RequestMapping({"/api/admin/face", "/api/teacher/face"})
public class StaffFaceStatusController {

    private final UserAccountRepository userAccountRepository;
    private final StaffFaceProfileRepository profileRepository;
    private final StaffAttendanceRepository attendanceRepository;

    public StaffFaceStatusController(
            UserAccountRepository userAccountRepository,
            StaffFaceProfileRepository profileRepository,
            StaffAttendanceRepository attendanceRepository
    ) {
        this.userAccountRepository = userAccountRepository;
        this.profileRepository = profileRepository;
        this.attendanceRepository = attendanceRepository;
    }

    public record StaffAttendanceEntry(
            LocalDate attendanceDate,
            LocalDateTime checkInAt,
            LocalDateTime checkOutAt
    ) {}

    public record FaceStatus(
            boolean enrolled,
            boolean active,
            LocalDateTime enrolledAt,
            StaffAttendanceEntry today
    ) {}

    @GetMapping("/status")
    @Transactional(readOnly = true)
    public ResponseEntity<FaceStatus> status(Authentication authentication) {
        UserAccount account = findAccount(authentication);
        StaffFaceProfile profile = profileRepository
                .findByUserAccount_Id(account.getId()).orElse(null);
        StaffAttendanceEntry today = attendanceRepository
                .findByUserAccount_IdAndAttendanceDate(
                        account.getId(), LocalDate.now())
                .map(this::toEntry)
                .orElse(null);
        FaceStatus body = new FaceStatus(
                profile != null,
                profile != null && profile.isActive(),
                profile != null ? profile.getEnrolledAt() : null,
                today);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
    }

    @GetMapping("/attendance/history")
    @Transactional(readOnly = true)
    public ResponseEntity<List<StaffAttendanceEntry>> history(
            Authentication authentication
    ) {
        UserAccount account = findAccount(authentication);
        List<StaffAttendanceEntry> rows = attendanceRepository
                .findAllByUserAccount_IdOrderByAttendanceDateDesc(account.getId())
                .stream().map(this::toEntry).toList();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(rows);
    }

    private StaffAttendanceEntry toEntry(StaffAttendance a) {
        return new StaffAttendanceEntry(
                a.getAttendanceDate(), a.getCheckInAt(), a.getCheckOutAt());
    }

    private UserAccount findAccount(Authentication authentication) {
        return userAccountRepository
                .findByLoginId(authentication.getName())
                .orElseThrow(() -> new UserAccountNotFoundException(
                        "Authenticated account was not found."));
    }
}
