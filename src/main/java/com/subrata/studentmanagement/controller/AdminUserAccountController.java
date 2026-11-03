package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.AdminPasswordResetResponse;
import com.subrata.studentmanagement.dto.CreateUserAccountRequest;
import com.subrata.studentmanagement.dto.UserAccountResponse;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.service.PasswordManagementService;
import com.subrata.studentmanagement.service.StudentAccountService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
@RestController
@RequestMapping("/api/admin/user-accounts")
public class AdminUserAccountController {
    private final StudentAccountService studentAccountService;
    private final PasswordManagementService passwordManagementService;
    public AdminUserAccountController(
            StudentAccountService studentAccountService,
            PasswordManagementService passwordManagementService) {
        this.studentAccountService = studentAccountService;
        this.passwordManagementService = passwordManagementService;
    }
    @PostMapping
    public ResponseEntity<UserAccountResponse> createAccount(
            @Valid @RequestBody CreateUserAccountRequest request) {
        UserAccount account =
                studentAccountService.createAccount(request);
        Long studentId = account.getStudent() == null
                ? null
                : account.getStudent().getId();
        UserAccountResponse response = new UserAccountResponse(
                account.getId(),
                account.getLoginId(),
                account.getRole(),
                studentId
        );
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
    @PostMapping("/{loginId}/reset-password")
    public ResponseEntity<AdminPasswordResetResponse> resetPassword(
            @PathVariable String loginId) {
        AdminPasswordResetResponse response =
                passwordManagementService.resetPasswordByAdmin(loginId);
        return ResponseEntity
                .ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }
}