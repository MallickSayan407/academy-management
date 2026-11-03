package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.TeacherResponseDTO;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.Teacher;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.AccountLinkConflictException;
import com.subrata.studentmanagement.exception.AccountRoleException;
import com.subrata.studentmanagement.exception.TeacherNotFoundException;
import com.subrata.studentmanagement.exception.UserAccountNotFoundException;
import com.subrata.studentmanagement.repository.TeacherRepository;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@Transactional
public class TeacherAccountService {
    private final UserAccountRepository userAccountRepository;
    private final TeacherRepository teacherRepository;
    public TeacherAccountService(
            UserAccountRepository userAccountRepository,
            TeacherRepository teacherRepository
    ) {
        this.userAccountRepository = userAccountRepository;
        this.teacherRepository = teacherRepository;
    }
    // ============================================================
    // LINK TEACHER ACCOUNT
    // ============================================================
    public TeacherResponseDTO linkTeacherAccount(
            String loginId,
            Long teacherId
    ) {
        if (loginId == null || loginId.isBlank()) {
            throw new IllegalArgumentException(
                    "Login ID is required"
            );
        }
        if (teacherId == null || teacherId <= 0) {
            throw new IllegalArgumentException(
                    "Teacher ID must be greater than 0"
            );
        }
        UserAccount account = userAccountRepository
                .findByLoginId(loginId.trim())
                .orElseThrow(() ->
                        new UserAccountNotFoundException(
                                "Account not found: " + loginId
                        )
                );
        if (account.getRole() != Role.TEACHER) {
            throw new AccountRoleException(
                    "Only TEACHER accounts can be linked to teachers"
            );
        }
        if (account.getStudent() != null) {
            throw new AccountLinkConflictException(
                    "This account is already linked to a student"
            );
        }
        if (account.getTeacher() != null) {
            throw new AccountLinkConflictException(
                    "This account is already linked to a teacher"
            );
        }
        Teacher teacher = teacherRepository.findById(teacherId)
                .orElseThrow(() ->
                        new TeacherNotFoundException(
                                "Teacher with ID " + teacherId + " not found"
                        )
                );
        if (!teacher.isActive()) {
            throw new AccountLinkConflictException(
                    "Cannot link an account to an inactive teacher"
            );
        }
        if (userAccountRepository.existsByTeacher_Id(teacherId)) {
            throw new AccountLinkConflictException(
                    "This teacher is already linked to another account"
            );
        }
        account.setTeacher(teacher);
        userAccountRepository.save(account);
        return convertToResponseDTO(teacher);
    }
    // ============================================================
    // GET CURRENT TEACHER PROFILE
    // ============================================================
    @Transactional(readOnly = true)
    public TeacherResponseDTO getCurrentTeacherProfile(
            String loginId
    ) {
        if (loginId == null || loginId.isBlank()) {
            throw new IllegalArgumentException(
                    "Login ID is required"
            );
        }
        UserAccount account = userAccountRepository
                .findByLoginIdAndRole(
                        loginId.trim(),
                        Role.TEACHER
                )
                .orElseThrow(() ->
                        new AccountRoleException(
                                "Authenticated account is not a teacher"
                        )
                );
        Teacher teacher = account.getTeacher();
        if (teacher == null) {
            throw new TeacherNotFoundException(
                    "No teacher profile is linked to this account"
            );
        }
        if (!teacher.isActive()) {
            throw new AccountRoleException(
                    "Inactive teachers cannot access their profile"
            );
        }
        return convertToResponseDTO(teacher);
    }
    // ============================================================
    // ENTITY -> RESPONSE DTO
    // ============================================================
    private TeacherResponseDTO convertToResponseDTO(Teacher teacher) {
        return new TeacherResponseDTO(
                teacher.getId(),
                teacher.getName(),
                teacher.getEmail(),
                teacher.getPhone(),
                teacher.getSubject(),
                teacher.getQualification(),
                teacher.getJoiningDate(),
                teacher.getDepartment(),
                teacher.isActive()
        );
    }
}