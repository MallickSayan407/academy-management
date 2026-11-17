package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.CreateUserAccountRequest;
import com.subrata.studentmanagement.dto.StudentResponseDTO;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.Student;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.AccountLinkConflictException;
import com.subrata.studentmanagement.exception.AccountRoleException;
import com.subrata.studentmanagement.exception.StudentNotFoundException;
import com.subrata.studentmanagement.exception.UserAccountNotFoundException;
import com.subrata.studentmanagement.repository.StudentRepository;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
@Service
public class StudentAccountService {
    private final StudentRepository studentRepository;
    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    public StudentAccountService(
            StudentRepository studentRepository,
            UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder) {
        this.studentRepository = studentRepository;
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
    }
    @Transactional
    public UserAccount createAccount(CreateUserAccountRequest request) {
        String loginId = request.loginId().trim();
        Role role = request.role();
        if (role != Role.STUDENT && role != Role.TEACHER) {
            throw new AccountRoleException(
                    "Only STUDENT and TEACHER accounts can be created here");
        }
        String requiredPrefix = role == Role.STUDENT ? "s" : "t";
        if (!loginId.regionMatches(
                true, 0, requiredPrefix, 0, requiredPrefix.length())) {
            throw new IllegalArgumentException(
                    "Login ID for " + role + " accounts must start with "
                            + requiredPrefix);
        }
        if (!StringUtils.hasText(request.password())
                || request.password().length() < 12
                || request.password().length() > 72) {
            throw new IllegalArgumentException(
                    "Password must contain 12-72 characters");
        }
        if (userAccountRepository.existsByLoginId(loginId)) {
            throw new AccountLinkConflictException(
                    "This login ID is already in use");
        }
        Student student = null;
        if (role == Role.STUDENT) {
            if (request.studentId() == null) {
                throw new IllegalArgumentException(
                        "Student ID is required for STUDENT accounts");
            }
            student = studentRepository.findById(request.studentId())
                    .orElseThrow(() ->
                            new StudentNotFoundException(
                                    "Student not found with ID: "
                                            + request.studentId()));
            if (userAccountRepository.existsByStudent_Id(student.getId())) {
                throw new AccountLinkConflictException(
                        "This student record is already linked to another account");
            }
        } else if (request.studentId() != null) {
            throw new IllegalArgumentException(
                    "Student ID must not be provided for TEACHER accounts");
        }
        UserAccount account = new UserAccount(
                loginId,
                passwordEncoder.encode(request.password()),
                role);
        if (student != null) {
            account.setStudent(student);
        }
        return userAccountRepository.save(account);
    }
    @Transactional
    public StudentResponseDTO linkStudentAccount(
            String loginId,
            Long studentId) {
        UserAccount account = userAccountRepository
                .findByLoginId(loginId)
                .orElseThrow(() ->
                        new UserAccountNotFoundException(
                                "User account not found"));
        if (account.getRole() != Role.STUDENT) {
            throw new AccountRoleException(
                    "Only STUDENT accounts can be linked to student records");
        }
        if (account.getTeacher() != null) {
            throw new AccountLinkConflictException(
                    "This account is already linked to a teacher");
        }
        if (account.getStudent() != null) {
            if (account.getStudent().getId().equals(studentId)) {
                throw new AccountLinkConflictException(
                        "This account is already linked to this student");
            }
            throw new AccountLinkConflictException(
                    "This account is already linked to another student");
        }
        Student student = studentRepository
                .findById(studentId)
                .orElseThrow(() ->
                        new StudentNotFoundException(
                                "Student not found with ID: " + studentId));
        if (userAccountRepository.existsByStudent_Id(studentId)) {
            throw new AccountLinkConflictException(
                    "This student record is already linked to another account");
        }
        account.setStudent(student);
        userAccountRepository.save(account);
        return toStudentResponse(student);
    }
    @Transactional(readOnly = true)
    public StudentResponseDTO getCurrentStudentProfile(String loginId) {
        UserAccount account = userAccountRepository
                .findByLoginIdAndRole(loginId, Role.STUDENT)
                .orElseThrow(() ->
                        new AccountRoleException(
                                "A STUDENT account is required"));
        Student student = account.getStudent();
        if (student == null) {
            throw new StudentNotFoundException(
                    "No student profile is linked to this account");
        }
        return toStudentResponse(student);
    }
    private StudentResponseDTO toStudentResponse(Student student) {
        return new StudentResponseDTO(
                student.getId(),
                student.getName(),
                student.getEmail(),
                student.getDepartment(),
                student.getYear(),
                student.getPhone());
    }
}