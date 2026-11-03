package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.AdminPasswordResetResponse;
import com.subrata.studentmanagement.dto.ChangePasswordRequest;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.AccountRoleException;
import com.subrata.studentmanagement.exception.UserAccountNotFoundException;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
@Service
public class PasswordManagementService {
    private static final int MIN_PASSWORD_LENGTH = 12;
    private static final int MAX_PASSWORD_BYTES = 72;
    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom = new SecureRandom();
    public PasswordManagementService(
            UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
    }
    @Transactional
    public void changePassword(
            String loginId,
            ChangePasswordRequest request) {
        UserAccount account = userAccountRepository
                .findByLoginId(loginId)
                .orElseThrow(() ->
                        new UserAccountNotFoundException(
                                "User account not found"));
        if (account.getRole() == Role.ADMIN) {
            throw new AccountRoleException(
                    "Admin password cannot be changed through this feature");
        }
        if (account.getRole() != Role.TEACHER
                && account.getRole() != Role.STUDENT) {
            throw new AccountRoleException(
                    "Only TEACHER and STUDENT accounts can change passwords");
        }
        if (!passwordEncoder.matches(
                request.currentPassword(),
                account.getPasswordHash())) {
            throw new IllegalArgumentException(
                    "Current password is incorrect");
        }
        validatePassword(request.newPassword());
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new IllegalArgumentException(
                    "New password and confirmation do not match");
        }
        if (passwordEncoder.matches(
                request.newPassword(),
                account.getPasswordHash())) {
            throw new IllegalArgumentException(
                    "New password must be different from the current password");
        }
        account.setPasswordHash(
                passwordEncoder.encode(request.newPassword()));
        account.setPasswordChangeRequired(false);
        userAccountRepository.save(account);
    }
    @Transactional
    public AdminPasswordResetResponse resetPasswordByAdmin(
            String loginId) {
        UserAccount account = userAccountRepository
                .findByLoginId(loginId.trim())
                .orElseThrow(() ->
                        new UserAccountNotFoundException(
                                "User account not found"));
        if (account.getRole() == Role.ADMIN) {
            throw new AccountRoleException(
                    "Admin password cannot be reset");
        }
        if (account.getRole() != Role.TEACHER
                && account.getRole() != Role.STUDENT) {
            throw new AccountRoleException(
                    "Only TEACHER and STUDENT account passwords can be reset");
        }
        String temporaryPassword = generateTemporaryPassword();
        account.setPasswordHash(
                passwordEncoder.encode(temporaryPassword));
        account.setPasswordChangeRequired(true);
        userAccountRepository.save(account);
        return new AdminPasswordResetResponse(
                account.getLoginId(),
                temporaryPassword,
                true
        );
    }
    private void validatePassword(String password) {
        if (!StringUtils.hasText(password)
                || password.codePointCount(0, password.length())
                        < MIN_PASSWORD_LENGTH
                || password.getBytes(StandardCharsets.UTF_8).length
                        > MAX_PASSWORD_BYTES) {
            throw new IllegalArgumentException(
                    "Password must contain at least 12 characters "
                    + "and no more than 72 UTF-8 bytes");
        }
    }
    private String generateTemporaryPassword() {
        byte[] randomBytes = new byte[24];
        secureRandom.nextBytes(randomBytes);
        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }
}