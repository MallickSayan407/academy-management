package com.subrata.studentmanagement.dto;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
public record CreateLeaveRequest(
        @NotNull(message = "Leave start date is required")
        @FutureOrPresent(message = "Leave start date cannot be in the past")
        LocalDate startDate,
        @NotNull(message = "Leave end date is required")
        LocalDate endDate,
        @NotBlank(message = "Leave reason is required")
        @Size(max = 2000, message = "Leave reason cannot exceed 2000 characters")
        String reason
) {
}
