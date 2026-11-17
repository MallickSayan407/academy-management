package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.LeaveRequestResponse;
import com.subrata.studentmanagement.dto.ReviewLeaveRequest;
import com.subrata.studentmanagement.service.LeaveManagementService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/teacher/leave-requests")
public class TeacherLeaveRequestController {
    private final LeaveManagementService leaveManagementService;
    public TeacherLeaveRequestController(
            LeaveManagementService leaveManagementService) {
        this.leaveManagementService = leaveManagementService;
    }
    @GetMapping
    public List<LeaveRequestResponse> getAssignedGroupLeaveRequests(
            Authentication authentication) {
        return leaveManagementService.getTeacherLeaveRequests(
                authentication.getName());
    }
    @PatchMapping("/{requestId}/review")
    public LeaveRequestResponse reviewLeaveRequest(
            @PathVariable Long requestId,
            @Valid @RequestBody ReviewLeaveRequest request,
            Authentication authentication) {
        return leaveManagementService.reviewLeaveRequest(
                authentication.getName(), requestId, request);
    }
}