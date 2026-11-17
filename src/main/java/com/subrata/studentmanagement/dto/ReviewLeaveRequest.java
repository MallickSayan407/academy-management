package com.subrata.studentmanagement.dto;
import com.subrata.studentmanagement.entity.LeaveRequestStatus;
import jakarta.validation.constraints.Size;
public record ReviewLeaveRequest(
        LeaveRequestStatus status,
        @Size(max = 1000, message = "Review remarks cannot exceed 1000 characters")
        String reviewRemarks
) {
}
