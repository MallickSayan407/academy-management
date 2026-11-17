package com.subrata.studentmanagement.dto;
import com.subrata.studentmanagement.entity.AssignmentStatus;
import jakarta.validation.constraints.NotNull;
public class AssignmentStatusUpdateDTO {
    @NotNull(message = "Assignment status is required")
    private AssignmentStatus status;
    public AssignmentStatus getStatus() { return status; }
    public void setStatus(AssignmentStatus status) { this.status = status; }
}