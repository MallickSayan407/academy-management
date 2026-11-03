package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.AttendanceSummaryResponse;
import com.subrata.studentmanagement.dto.StudentDashboardResponse;
import com.subrata.studentmanagement.dto.StudentResponseDTO;
import com.subrata.studentmanagement.service.AttendanceService;
import com.subrata.studentmanagement.service.StudentAccountService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
@RestController
@RequestMapping("/api/student")
public class StudentDashboardController {
    private final StudentAccountService studentAccountService;
    private final AttendanceService attendanceService;
    public StudentDashboardController(
            StudentAccountService studentAccountService,
            AttendanceService attendanceService) {
        this.studentAccountService = studentAccountService;
        this.attendanceService = attendanceService;
    }
    @GetMapping("/dashboard")
    public StudentDashboardResponse getDashboard(
            Authentication authentication) {
        String loginId = authentication.getName();
        StudentResponseDTO profile =
                studentAccountService.getCurrentStudentProfile(loginId);
        AttendanceSummaryResponse attendanceSummary =
                attendanceService.getStudentSummary(loginId);
        String attendanceMessage;
        if (attendanceSummary.totalRecords() == 0) {
            attendanceMessage =
                    "Attendance tracking is available. No attendance records have been recorded yet.";
        } else {
            attendanceMessage = String.format(
                    "Total records: %d, Present: %d, Absent: %d, Late: %d, Leave: %d, Attendance percentage: %s%%.",
                    attendanceSummary.totalRecords(),
                    attendanceSummary.present(),
                    attendanceSummary.absent(),
                    attendanceSummary.late(),
                    attendanceSummary.leave(),
                    attendanceSummary.attendancePercentage().toPlainString()
            );
        }
        return new StudentDashboardResponse(
                profile,
                new StudentDashboardResponse.FeatureStatus(
                        "AVAILABLE",
                        attendanceMessage
                ),
                new StudentDashboardResponse.FeatureStatus(
                        "NOT_IMPLEMENTED",
                        "Marks and results are not available yet."
                ),
                new StudentDashboardResponse.FeatureStatus(
                        "NOT_IMPLEMENTED",
                        "The academic routine is not available yet."
                ),
                new StudentDashboardResponse.FeatureStatus(
                        "NOT_IMPLEMENTED",
                        "Performance reviews are not available yet."
                )
        );
    }
}