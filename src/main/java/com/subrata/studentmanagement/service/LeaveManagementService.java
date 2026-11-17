package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.CreateLeaveRequest;
import com.subrata.studentmanagement.dto.LeaveRequestResponse;
import com.subrata.studentmanagement.dto.ReviewLeaveRequest;
import com.subrata.studentmanagement.entity.AcademicGroup;
import com.subrata.studentmanagement.entity.Department;
import com.subrata.studentmanagement.entity.LeaveRequest;
import com.subrata.studentmanagement.entity.LeaveRequestStatus;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.Semester;
import com.subrata.studentmanagement.entity.Student;
import com.subrata.studentmanagement.entity.StudentEnrollment;
import com.subrata.studentmanagement.entity.StudentEnrollmentStatus;
import com.subrata.studentmanagement.entity.Teacher;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.AccountRoleException;
import com.subrata.studentmanagement.exception.LeaveConflictException;
import com.subrata.studentmanagement.exception.LeaveRequestNotFoundException;
import com.subrata.studentmanagement.exception.StudentEnrollmentNotFoundException;
import com.subrata.studentmanagement.exception.StudentNotFoundException;
import com.subrata.studentmanagement.repository.AcademicGroupRepository;
import com.subrata.studentmanagement.repository.LeaveRequestRepository;
import com.subrata.studentmanagement.repository.StudentEnrollmentRepository;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
@Service
public class LeaveManagementService {
    private static final int MAX_REASON_LENGTH = 2000;
    private static final int MAX_REVIEW_REMARKS_LENGTH = 1000;
    private static final List<LeaveRequestStatus> OVERLAPPING_STATUSES =
            List.of(LeaveRequestStatus.PENDING, LeaveRequestStatus.APPROVED);
    private final LeaveRequestRepository leaveRequestRepository;
    private final UserAccountRepository userAccountRepository;
    private final StudentEnrollmentRepository studentEnrollmentRepository;
    private final AcademicGroupRepository academicGroupRepository;
    public LeaveManagementService(
            LeaveRequestRepository leaveRequestRepository,
            UserAccountRepository userAccountRepository,
            StudentEnrollmentRepository studentEnrollmentRepository,
            AcademicGroupRepository academicGroupRepository) {
        this.leaveRequestRepository = leaveRequestRepository;
        this.userAccountRepository = userAccountRepository;
        this.studentEnrollmentRepository = studentEnrollmentRepository;
        this.academicGroupRepository = academicGroupRepository;
    }
    @Transactional
    public LeaveRequestResponse createStudentLeaveRequest(
            String loginId, CreateLeaveRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Leave request details are required");
        }
        validateRequestedDatesAndReason(
                request.startDate(), request.endDate(), request.reason());
        Student student = getAuthenticatedStudent(loginId);
        StudentEnrollment currentEnrollment = studentEnrollmentRepository
                .findByStudentIdAndStatus(student.getId(), StudentEnrollmentStatus.ACTIVE)
                .orElseThrow(() -> new StudentEnrollmentNotFoundException(
                        "No active academic enrollment is available for this student"));
        // Serialize leave creation for this enrollment to prevent concurrent overlapping requests.
        StudentEnrollment enrollment = studentEnrollmentRepository
                .findByIdForUpdate(currentEnrollment.getId())
                .orElseThrow(() -> new StudentEnrollmentNotFoundException(
                        "The student's active enrollment could not be found"));
        if (enrollment.getStatus() != StudentEnrollmentStatus.ACTIVE
                || enrollment.getStudent() == null
                || !enrollment.getStudent().getId().equals(student.getId())) {
            throw new StudentEnrollmentNotFoundException(
                    "The student's active enrollment is no longer available");
        }
        boolean overlapExists = leaveRequestRepository
                .existsByStudentEnrollment_IdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        enrollment.getId(),
                        OVERLAPPING_STATUSES,
                        request.endDate(),
                        request.startDate());
        if (overlapExists) {
            throw new LeaveConflictException(
                    "An active leave request already overlaps the requested dates");
        }
        LeaveRequest leaveRequest = new LeaveRequest();
        leaveRequest.setStudentEnrollment(enrollment);
        leaveRequest.setStartDate(request.startDate());
        leaveRequest.setEndDate(request.endDate());
        leaveRequest.setReason(request.reason().trim());
        leaveRequest.setStatus(LeaveRequestStatus.PENDING);
        return toResponse(leaveRequestRepository.saveAndFlush(leaveRequest));
    }
    @Transactional(readOnly = true)
    public List<LeaveRequestResponse> getStudentLeaveRequests(String loginId) {
        Student student = getAuthenticatedStudent(loginId);
        return leaveRequestRepository
                .findAllByStudentEnrollment_Student_IdOrderByCreatedAtDesc(student.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }
    @Transactional(readOnly = true)
    public LeaveRequestResponse getStudentLeaveRequest(String loginId, Long requestId) {
        Student student = getAuthenticatedStudent(loginId);
        LeaveRequest leaveRequest = leaveRequestRepository
                .findByIdAndStudentEnrollment_Student_Id(requestId, student.getId())
                .orElseThrow(() -> new LeaveRequestNotFoundException(
                        "Leave request not found"));
        return toResponse(leaveRequest);
    }
    @Transactional
    public LeaveRequestResponse cancelStudentLeaveRequest(String loginId, Long requestId) {
        Student student = getAuthenticatedStudent(loginId);
        LeaveRequest leaveRequest = leaveRequestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new LeaveRequestNotFoundException(
                        "Leave request not found"));
        if (leaveRequest.getStudentEnrollment() == null
                || leaveRequest.getStudentEnrollment().getStudent() == null
                || !leaveRequest.getStudentEnrollment().getStudent().getId()
                        .equals(student.getId())) {
            throw new LeaveRequestNotFoundException("Leave request not found");
        }
        if (leaveRequest.getStatus() != LeaveRequestStatus.PENDING) {
            throw new LeaveConflictException(
                    "Only pending leave requests can be cancelled");
        }
        leaveRequest.setStatus(LeaveRequestStatus.CANCELLED);
        return toResponse(leaveRequestRepository.saveAndFlush(leaveRequest));
    }
    @Transactional(readOnly = true)
    public List<LeaveRequestResponse> getTeacherLeaveRequests(String loginId) {
        TeacherContext context = getTeacherContext(loginId);
        return leaveRequestRepository
                .findAllByStudentEnrollment_AcademicGroup_IdOrderByCreatedAtDesc(
                        context.group().getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }
    @Transactional
    public LeaveRequestResponse reviewLeaveRequest(
            String loginId, Long requestId, ReviewLeaveRequest request) {
        if (request == null || request.status() == null) {
            throw new IllegalArgumentException("A review decision is required");
        }
        if (request.status() != LeaveRequestStatus.APPROVED
                && request.status() != LeaveRequestStatus.REJECTED) {
            throw new IllegalArgumentException(
                    "A leave request can only be approved or rejected");
        }
        String remarks = request.reviewRemarks();
        if (remarks != null && remarks.length() > MAX_REVIEW_REMARKS_LENGTH) {
            throw new IllegalArgumentException(
                    "Review remarks must not exceed 1000 characters");
        }
        if (request.status() == LeaveRequestStatus.REJECTED
                && (remarks == null || remarks.isBlank())) {
            throw new IllegalArgumentException(
                    "Review remarks are required when rejecting a leave request");
        }
        TeacherContext context = getTeacherContext(loginId);
        AcademicGroup lockedGroup = academicGroupRepository
                .findActiveAssignedGroupForUpdate(
                        context.group().getId(), context.teacher().getId())
                .orElseThrow(() -> new AccountRoleException(
                        "Your assigned academic group is no longer active or assigned to you"));
        LeaveRequest leaveRequest = leaveRequestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new LeaveRequestNotFoundException(
                        "Leave request not found"));
        if (leaveRequest.getStudentEnrollment() == null
                || leaveRequest.getStudentEnrollment().getAcademicGroup() == null
                || !leaveRequest.getStudentEnrollment().getAcademicGroup().getId()
                        .equals(lockedGroup.getId())) {
            throw new LeaveRequestNotFoundException("Leave request not found");
        }
        if (leaveRequest.getStatus() != LeaveRequestStatus.PENDING) {
            throw new LeaveConflictException(
                    "Only pending leave requests can be reviewed");
        }
        leaveRequest.setStatus(request.status());
        leaveRequest.setReviewedBy(context.teacher());
        leaveRequest.setReviewedAt(LocalDateTime.now());
        leaveRequest.setReviewRemarks(
                remarks == null || remarks.isBlank() ? null : remarks.trim());
        return toResponse(leaveRequestRepository.saveAndFlush(leaveRequest));
    }
    @Transactional(readOnly = true)
    public List<LeaveRequestResponse> getAllLeaveRequests() {
        return leaveRequestRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }
    @Transactional(readOnly = true)
    public LeaveRequestResponse getLeaveRequestById(Long requestId) {
        LeaveRequest leaveRequest = leaveRequestRepository.findById(requestId)
                .orElseThrow(() -> new LeaveRequestNotFoundException(
                        "Leave request not found"));
        return toResponse(leaveRequest);
    }
    private Student getAuthenticatedStudent(String loginId) {
        UserAccount account = userAccountRepository
                .findByLoginIdAndRole(loginId, Role.STUDENT)
                .orElseThrow(() -> new AccountRoleException(
                        "A STUDENT account is required"));
        if (!account.isEnabled()) {
            throw new AccountRoleException("This student account is disabled");
        }
        Student student = account.getStudent();
        if (student == null) {
            throw new StudentNotFoundException(
                    "No student profile is linked to this account");
        }
        return student;
    }
    private TeacherContext getTeacherContext(String loginId) {
        UserAccount account = userAccountRepository
                .findByLoginIdAndRole(loginId, Role.TEACHER)
                .orElseThrow(() -> new AccountRoleException(
                        "A TEACHER account is required"));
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
            throw new AccountRoleException(
                    "Your assigned academic group is inactive");
        }
        return new TeacherContext(teacher, group);
    }
    private void validateRequestedDatesAndReason(
            LocalDate startDate, LocalDate endDate, String reason) {
        if (startDate == null || startDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Leave start date must be today or a future date");
        }
        if (endDate == null || endDate.isBefore(startDate)) {
            throw new IllegalArgumentException(
                    "Leave end date must be on or after the start date");
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Leave reason is required");
        }
        if (reason.length() > MAX_REASON_LENGTH) {
            throw new IllegalArgumentException(
                    "Leave reason must not exceed 2000 characters");
        }
    }
    private LeaveRequestResponse toResponse(LeaveRequest leaveRequest) {
        StudentEnrollment enrollment = leaveRequest.getStudentEnrollment();
        Student student = enrollment.getStudent();
        AcademicGroup group = enrollment.getAcademicGroup();
        Department department = group.getDepartment();
        Semester semester = group.getSemester();
        Teacher reviewer = leaveRequest.getReviewedBy();
        return new LeaveRequestResponse(
                leaveRequest.getId(),
                student.getId(),
                student.getName(),
                enrollment.getId(),
                group.getId(),
                department.getDepartmentCode(),
                department.getDepartmentName(),
                semester.getSemesterNumber(),
                semester.getSemesterName(),
                leaveRequest.getStartDate(),
                leaveRequest.getEndDate(),
                leaveRequest.getReason(),
                leaveRequest.getStatus(),
                reviewer == null ? null : reviewer.getId(),
                reviewer == null ? null : reviewer.getName(),
                leaveRequest.getReviewedAt(),
                leaveRequest.getReviewRemarks(),
                leaveRequest.getCreatedAt(),
                leaveRequest.getUpdatedAt());
    }
    private record TeacherContext(Teacher teacher, AcademicGroup group) {
    }
}