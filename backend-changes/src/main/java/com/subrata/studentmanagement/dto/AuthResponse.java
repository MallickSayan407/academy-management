package com.subrata.studentmanagement.dto;

import com.subrata.studentmanagement.entity.Role;

public record AuthResponse(
        Long id,
        String loginId,
        Role role,
        boolean passwordChangeRequired
) {
}
