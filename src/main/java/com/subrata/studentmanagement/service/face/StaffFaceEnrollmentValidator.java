package com.subrata.studentmanagement.service.face;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.Teacher;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.AccountRoleException;
import com.subrata.studentmanagement.exception.TeacherNotFoundException;
import com.subrata.studentmanagement.exception.UserAccountNotFoundException;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class StaffFaceEnrollmentValidator {
    private final UserAccountRepository userAccountRepository;
    public StaffFaceEnrollmentValidator(
            UserAccountRepository userAccountRepository
    ) {
        this.userAccountRepository = userAccountRepository;
    }
    @Transactional(readOnly = true)
    public Long validateCurrentStaff(String authenticatedLoginId) {
        if (authenticatedLoginId == null
                || authenticatedLoginId.isBlank()) {
            throw new IllegalArgumentException(
                    "Authenticated account is required."
            );
        }
        UserAccount account = userAccountRepository
                .findByLoginId(authenticatedLoginId.trim())
                .orElseThrow(() ->
                        new UserAccountNotFoundException(
                                "Authenticated account was not found."
                        )
                );
        validateEligibleAccount(account);
        return account.getId();
    }
    static void validateEligibleAccount(UserAccount account) {
        if (!account.isEnabled()) {
            throw new AccountRoleException(
                    "Disabled accounts cannot enroll a face."
            );
        }
        if (account.getRole() == Role.ADMIN) {
            return;
        }
        if (account.getRole() != Role.TEACHER) {
            throw new AccountRoleException(
                    "Only ADMIN and TEACHER accounts can enroll faces."
            );
        }
        Teacher teacher = account.getTeacher();
        if (teacher == null) {
            throw new TeacherNotFoundException(
                    "No teacher profile is linked to this account."
            );
        }
        if (!teacher.isActive()) {
            throw new AccountRoleException(
                    "Inactive teachers cannot enroll a face."
            );
        }
    }
}