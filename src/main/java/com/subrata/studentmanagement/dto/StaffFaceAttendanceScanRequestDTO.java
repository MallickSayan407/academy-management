package com.subrata.studentmanagement.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public record StaffFaceAttendanceScanRequestDTO(
        @NotBlank(message = "Face image is required")
        @Size(
                max = 5592408,
                message = "Face image exceeds the maximum allowed size"
        )
        String imageBase64
) {
}
