package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.CreateLeaveRequest;
import com.subrata.studentmanagement.dto.LeaveRequestResponse;
import com.subrata.studentmanagement.service.LeaveManagementService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/student/leave-requests")
public class StudentLeaveRequestController {
    private final LeaveManagementService leaveManagementService;
    public StudentLeaveRequestController(
            LeaveManagementService leaveManagementService) {
        this.leaveManagementService = leaveManagementService;
    }
    @PostMapping
    public LeaveRequestResponse submitLeaveRequest(
            @Valid @RequestBody CreateLeaveRequest request,
            Authentication authentication) {
        return leaveManagementService.createStudentLeaveRequest(
                authentication.getName(), request);
    }
    @GetMapping
    public List<LeaveRequestResponse> getMyLeaveRequests(
            Authentication authentication) {
        return leaveManagementService.getStudentLeaveRequests(
                authentication.getName());
    }
    @GetMapping("/{requestId}")
    public LeaveRequestResponse getMyLeaveRequest(
            @PathVariable Long requestId,
            Authentication authentication) {
        return leaveManagementService.getStudentLeaveRequest(
                authentication.getName(), requestId);
    }
    @PatchMapping("/{requestId}/cancel")
    public LeaveRequestResponse cancelMyLeaveRequest(
            @PathVariable Long requestId,
            Authentication authentication) {
        return leaveManagementService.cancelStudentLeaveRequest(
                authentication.getName(), requestId);
    }
}