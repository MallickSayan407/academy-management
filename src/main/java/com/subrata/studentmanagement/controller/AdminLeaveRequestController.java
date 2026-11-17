package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.LeaveRequestResponse;
import com.subrata.studentmanagement.service.LeaveManagementService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/admin/leave-requests")
public class AdminLeaveRequestController {
    private final LeaveManagementService leaveManagementService;
    public AdminLeaveRequestController(
            LeaveManagementService leaveManagementService) {
        this.leaveManagementService = leaveManagementService;
    }
    @GetMapping
    public List<LeaveRequestResponse> getAllLeaveRequests() {
        return leaveManagementService.getAllLeaveRequests();
    }
    @GetMapping("/{requestId}")
    public LeaveRequestResponse getLeaveRequest(
            @PathVariable Long requestId) {
        return leaveManagementService.getLeaveRequestById(requestId);
    }
}