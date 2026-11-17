package com.subrata.studentmanagement.service;

import com.subrata.studentmanagement.dto.AcademicGroupResponseDTO;
import com.subrata.studentmanagement.dto.StudentEnrollmentResponseDTO;
import com.subrata.studentmanagement.entity.AcademicGroup;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.StudentEnrollmentStatus;
import com.subrata.studentmanagement.entity.Teacher;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.AccountRoleException;
import com.subrata.studentmanagement.repository.AcademicGroupRepository;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Read-only helper so a class teacher can discover the group they are
 * assigned to and the ACTIVE enrollments inside it. The front end needs
 * the enrollment IDs to record attendance.
 */
@Service
public class TeacherAcademicGroupService {

    private final UserAccountRepository userAccountRepository;
    private final AcademicGroupRepository academicGroupRepository;
    private final AcademicGroupService academicGroupService;
    private final StudentEnrollmentService studentEnrollmentService;

    public TeacherAcademicGroupService(
            UserAccountRepository userAccountRepository,
            AcademicGroupRepository academicGroupRepository,
            AcademicGroupService academicGroupService,
            StudentEnrollmentService studentEnrollmentService
    ) {
        this.userAccountRepository = userAccountRepository;
        this.academicGroupRepository = academicGroupRepository;
        this.academicGroupService = academicGroupService;
        this.studentEnrollmentService = studentEnrollmentService;
    }

    @Transactional(readOnly = true)
    public AcademicGroupResponseDTO getAssignedGroup(String loginId) {
        return academicGroupService.getAcademicGroupById(
                resolveAssignedGroup(loginId).getId());
    }

    @Transactional(readOnly = true)
    public List<StudentEnrollmentResponseDTO> getAssignedGroupStudents(
            String loginId
    ) {
        AcademicGroup group = resolveAssignedGroup(loginId);
        return studentEnrollmentService
                .getGroupEnrollments(group.getId())
                .stream()
                .filter(e -> e.status() == StudentEnrollmentStatus.ACTIVE)
                .toList();
    }

    private AcademicGroup resolveAssignedGroup(String loginId) {
        UserAccount account = userAccountRepository
                .findByLoginIdAndRole(loginId, Role.TEACHER)
                .orElseThrow(() ->
                        new AccountRoleException("A TEACHER account is required"));
        if (!account.isEnabled()) {
            throw new AccountRoleException("This teacher account is disabled");
        }
        Teacher teacher = account.getTeacher();
        if (teacher == null || !teacher.isActive()) {
            throw new AccountRoleException(
                    "No active teacher profile is linked to this account");
        }
        AcademicGroup group = academicGroupRepository
                .findByClassTeacherId(teacher.getId())
                .orElseThrow(() -> new AccountRoleException(
                        "You are not assigned as a class teacher to any academic group"));
        if (!group.isActive()) {
            throw new AccountRoleException("Your assigned academic group is inactive");
        }
        return group;
    }
}
