package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.StaffFaceAttendanceScanRequestDTO;
import com.subrata.studentmanagement.service.face.StaffFaceAttendanceService;
import com.subrata.studentmanagement.service.face.StaffFaceAttendanceTransactionService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
@RestController
@RequestMapping({
        "/api/admin/face",
        "/api/teacher/face"
})
public class StaffFaceAttendanceController {
    private final StaffFaceAttendanceService attendanceService;
    public StaffFaceAttendanceController(
            StaffFaceAttendanceService attendanceService
    ) {
        this.attendanceService = attendanceService;
    }
    @PostMapping("/attendance/scan")
    public ResponseEntity<StaffFaceAttendanceTransactionService.AttendanceScanResult>
    scanCurrentStaffFace(
            @Valid @RequestBody StaffFaceAttendanceScanRequestDTO request,
            Authentication authentication
    ) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        StaffFaceAttendanceTransactionService.AttendanceScanResult result =
                attendanceService.scanCurrentStaff(
                        authentication.getName(),
                        request.imageBase64()
                );
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(result);
    }
}
