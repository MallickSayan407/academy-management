package com.subrata.studentmanagement.dto;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
public record TeacherRequestDTO(
        @NotBlank(message = "Teacher name is required")
        @Size(max = 100, message = "Name cannot exceed 100 characters")
        String name,
        @NotBlank(message = "Email is required")
        @Email(message = "Enter a valid email")
        @Size(max = 150, message = "Email cannot exceed 150 characters")
        String email,
        @Pattern(
                regexp = "^[0-9]{10}$",
                message = "Phone number must contain exactly 10 digits"
        )
        String phone,
        @NotBlank(message = "Subject is required")
        @Size(max = 100, message = "Subject cannot exceed 100 characters")
        String subject,
        @Size(max = 150, message = "Qualification cannot exceed 150 characters")
        String qualification,
        @PastOrPresent(message = "Joining date cannot be in the future")
        LocalDate joiningDate,
        @NotBlank(message = "Department is required")
        @Size(max = 100, message = "Department cannot exceed 100 characters")
        String department
) {
    public TeacherRequestDTO {
        if (phone != null) {
            phone = phone.trim();
            if (phone.isEmpty()) {
                phone = null;
            }
        }
    }
}
