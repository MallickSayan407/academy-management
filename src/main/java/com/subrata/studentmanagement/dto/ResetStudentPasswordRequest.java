
package com.subrata.studentmanagement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetStudentPasswordRequest(

        @NotBlank(message = "Login ID is required")
        @Size(max = 50, message = "Login ID must not exceed 50 characters")
        String loginId,

        @NotBlank(message = "New password is required")
        @Size(
                min = 12,
                max = 72,
                message = "Password must contain 12-72 characters"
        )
        String newPassword

) {
}
