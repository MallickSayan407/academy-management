package com.subrata.studentmanagement.dto;
import com.subrata.studentmanagement.entity.Role;
public record UserAccountResponse(
        Long id,
        String loginId,
        Role role,
        Long studentId
) {
}