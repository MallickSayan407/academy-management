package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.AttendanceRequest;
import com.subrata.studentmanagement.dto.AttendanceResponse;
import com.subrata.studentmanagement.dto.AttendanceSummaryResponse;
import com.subrata.studentmanagement.entity.AcademicGroup;
import com.subrata.studentmanagement.entity.Attendance;
import com.subrata.studentmanagement.entity.AttendanceStatus;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.Student;
import com.subrata.studentmanagement.entity.StudentEnrollment;
import com.subrata.studentmanagement.entity.StudentEnrollmentStatus;
import com.subrata.studentmanagement.entity.Teacher;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.AccountRoleException;
import com.subrata.studentmanagement.exception.StudentEnrollmentNotFoundException;
import com.subrata.studentmanagement.exception.StudentNotFoundException;
import com.subrata.studentmanagement.repository.AcademicGroupRepository;
import com.subrata.studentmanagement.repository.AttendanceRepository;
import com.subrata.studentmanagement.repository.StudentEnrollmentRepository;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
@Service
public class AttendanceService {
    private final AttendanceRepository attendanceRepository;
    private final StudentEnrollmentRepository studentEnrollmentRepository;
    private final UserAccountRepository userAccountRepository;
    private final AcademicGroupRepository academicGroupRepository;
    public AttendanceService(
            AttendanceRepository attendanceRepository,
            StudentEnrollmentRepository studentEnrollmentRepository,
            UserAccountRepository userAccountRepository,
            AcademicGroupRepository academicGroupRepository) {
        this.attendanceRepository = attendanceRepository;
        this.studentEnrollmentRepository = studentEnrollmentRepository;
        this.userAccountRepository = userAccountRepository;
        this.academicGroupRepository = academicGroupRepository;
    }
    @Transactional
    public AttendanceResponse recordAttendance(
            AttendanceRequest request,
            String recordedBy,
            Role actorRole) {
        if (actorRole != Role.TEACHER) {
            throw new AccountRoleException(
                    "Only TEACHER accounts can record attendance");
        }
        validateAttendanceDate(request.attendanceDate());
        StudentEnrollment enrollment = studentEnrollmentRepository
                .findByIdForUpdate(request.enrollmentId())
                .orElseThrow(() ->
                        new StudentEnrollmentNotFoundException(
                                "Student enrollment not found with ID: "
                                        + request.enrollmentId()));
        if (enrollment.getStatus() != StudentEnrollmentStatus.ACTIVE) {
            throw new IllegalArgumentException(
                    "Attendance can only be recorded for ACTIVE enrollments");
        }
        AcademicGroup academicGroup = enrollment.getAcademicGroup();
        if (actorRole == Role.TEACHER) {
            AcademicGroup assignedGroup =
                    getTeacherAssignedGroup(recordedBy);
            if (!assignedGroup.getId().equals(academicGroup.getId())) {
                throw new AccountRoleException(
                        "You can only record attendance for your assigned academic group");
            }
        }
        Student student = enrollment.getStudent();
        if (attendanceRepository.existsByStudent_IdAndAttendanceDate(
                student.getId(), request.attendanceDate())) {
            throw new IllegalArgumentException(
                    "Attendance already exists for this student and date");
        }
        Attendance attendance = new Attendance();
        attendance.setStudent(student);
        attendance.setStudentEnrollment(enrollment);
        attendance.setAttendanceDate(request.attendanceDate());
        attendance.setStatus(request.status());
        attendance.setRemarks(normalizeRemarks(request.remarks()));
        attendance.setRecordedBy(recordedBy);
        try {
            return toResponse(
                    attendanceRepository.saveAndFlush(attendance));
        } catch (DataIntegrityViolationException ex) {
            if (isAttendanceUniqueConstraintViolation(ex)) {
                throw new com.subrata.studentmanagement.exception.AttendanceConflictException(
                        "Attendance already exists for this student and date");
            }
            throw ex;
        }
    }
    @Transactional
    public AttendanceResponse updateAttendance(
            Long attendanceId,
            AttendanceRequest request) {
        Attendance attendance = attendanceRepository.findById(attendanceId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Attendance not found with ID: " + attendanceId));
        return applyAttendanceCorrection(attendance, request);
    }
    @Transactional
    public AttendanceResponse updateTeacherAttendance(
            Long attendanceId,
            AttendanceRequest request,
            String loginId) {
        AcademicGroup assignedGroup = getTeacherAssignedGroup(loginId);
        Attendance attendance = attendanceRepository
                .findByIdAndStudentEnrollment_AcademicGroup_Id(
                        attendanceId, assignedGroup.getId())
                .orElseThrow(() -> new AccountRoleException(
                        "Attendance not found in your assigned academic group"));
        return applyAttendanceCorrection(attendance, request);
    }
    private AttendanceResponse applyAttendanceCorrection(
            Attendance attendance,
            AttendanceRequest request) {
        validateAttendanceDate(request.attendanceDate());
        StudentEnrollment existingEnrollment =
                attendance.getStudentEnrollment();
        if (existingEnrollment == null) {
            throw new IllegalArgumentException(
                    "Legacy attendance without an enrollment link cannot be corrected through this endpoint");
        }
        if (!existingEnrollment.getId().equals(request.enrollmentId())) {
            throw new IllegalArgumentException(
                    "Attendance cannot be reassigned to another enrollment");
        }
        Student student = attendance.getStudent();
        boolean duplicate = attendanceRepository
                .existsByStudent_IdAndAttendanceDateAndIdNot(
                        student.getId(),
                        request.attendanceDate(),
                        attendance.getId());
        if (duplicate) {
            throw new IllegalArgumentException(
                    "Another attendance record already exists for this student and date");
        }
        attendance.setAttendanceDate(request.attendanceDate());
        attendance.setStatus(request.status());
        attendance.setRemarks(normalizeRemarks(request.remarks()));
        // Preserve the original recordedBy and recordedAt audit values.
        try {
            return toResponse(attendanceRepository.saveAndFlush(attendance));
        } catch (DataIntegrityViolationException ex) {
            if (isAttendanceUniqueConstraintViolation(ex)) {
                throw new com.subrata.studentmanagement.exception.AttendanceConflictException(
                        "Another attendance record already exists for this student and date");
            }
            throw ex;
        }
    }
    private boolean isAttendanceUniqueConstraintViolation(
            DataIntegrityViolationException exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof org.hibernate.exception.ConstraintViolationException violation) {
                String constraintName = violation.getConstraintName();
                return "uk_attendance_student_date".equalsIgnoreCase(constraintName)
                        || "uk_attendance_enrollment_date".equalsIgnoreCase(constraintName);
            }
        }
        return false;
    }
    @Transactional(readOnly = true)
    public List<AttendanceResponse> getAllAttendance() {
        return attendanceRepository.findAllByOrderByAttendanceDateDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }
    @Transactional(readOnly = true)
    public List<AttendanceResponse> getAttendanceByDateRange(
            LocalDate startDate,
            LocalDate endDate) {
        validateDateRange(startDate, endDate);
        return attendanceRepository
                .findByAttendanceDateBetweenOrderByAttendanceDateDesc(
                        startDate, endDate)
                .stream()
                .map(this::toResponse)
                .toList();
    }
    @Transactional(readOnly = true)
    public List<AttendanceResponse> getTeacherAttendance(
            String loginId,
            LocalDate startDate,
            LocalDate endDate) {
        AcademicGroup assignedGroup = getTeacherAssignedGroup(loginId);
        if (startDate == null && endDate == null) {
            return attendanceRepository
                    .findByStudentEnrollment_AcademicGroup_IdOrderByAttendanceDateDesc(
                            assignedGroup.getId())
                    .stream()
                    .map(this::toResponse)
                    .toList();
        }
        validateDateRange(startDate, endDate);
        return attendanceRepository
                .findByStudentEnrollment_AcademicGroup_IdAndAttendanceDateBetweenOrderByAttendanceDateDesc(
                        assignedGroup.getId(), startDate, endDate)
                .stream()
                .map(this::toResponse)
                .toList();
    }
    @Transactional(readOnly = true)
    public List<AttendanceResponse> getStudentAttendance(
            String loginId,
            LocalDate startDate,
            LocalDate endDate) {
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
        if (startDate == null && endDate == null) {
            return attendanceRepository
                    .findByStudent_IdOrderByAttendanceDateDesc(student.getId())
                    .stream()
                    .map(this::toResponse)
                    .toList();
        }
        validateDateRange(startDate, endDate);
        return attendanceRepository
                .findByStudent_IdAndAttendanceDateBetweenOrderByAttendanceDateDesc(
                        student.getId(), startDate, endDate)
                .stream()
                .map(this::toResponse)
                .toList();
    }
    @Transactional(readOnly = true)
    public AttendanceSummaryResponse getStudentSummary(String loginId) {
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
        List<Attendance> records =
                attendanceRepository.findByStudent_IdOrderByAttendanceDateDesc(
                        student.getId());
        Map<AttendanceStatus, Long> counts =
                new EnumMap<>(AttendanceStatus.class);
        for (AttendanceStatus status : AttendanceStatus.values()) {
            counts.put(status, 0L);
        }
        for (Attendance record : records) {
            counts.merge(record.getStatus(), 1L, Long::sum);
        }
        long total = records.size();
        long present = counts.get(AttendanceStatus.PRESENT);
        long late = counts.get(AttendanceStatus.LATE);
        BigDecimal percentage = total == 0
                ? BigDecimal.ZERO.setScale(2)
                : BigDecimal.valueOf(present + late)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(
                                BigDecimal.valueOf(total),
                                2,
                                RoundingMode.HALF_UP
                        );
        return new AttendanceSummaryResponse(
                student.getId(),
                total,
                present,
                counts.get(AttendanceStatus.ABSENT),
                late,
                counts.get(AttendanceStatus.LEAVE),
                percentage
        );
    }
    private AcademicGroup getTeacherAssignedGroup(String loginId) {
        UserAccount account = userAccountRepository
                .findByLoginIdAndRole(loginId, Role.TEACHER)
                .orElseThrow(() ->
                        new AccountRoleException(
                                "A TEACHER account is required"));
        if (!account.isEnabled()) {
            throw new AccountRoleException(
                    "This teacher account is disabled");
        }
        Teacher teacher = account.getTeacher();
        if (teacher == null || !teacher.isActive()) {
            throw new AccountRoleException(
                    "No active teacher profile is linked to this account");
        }
        AcademicGroup assignedGroup = academicGroupRepository
                .findByClassTeacherId(teacher.getId())
                .orElseThrow(() ->
                        new AccountRoleException(
                                "You are not assigned as a class teacher to any academic group"));
        if (!assignedGroup.isActive()) {
            throw new AccountRoleException(
                    "Your assigned academic group is inactive");
        }
        return assignedGroup;
    }
    private void validateAttendanceDate(LocalDate attendanceDate) {
        if (attendanceDate == null) {
            throw new IllegalArgumentException(
                    "Attendance date is required");
        }
        if (attendanceDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Attendance cannot be recorded for a future date");
        }
    }
    private void validateDateRange(
            LocalDate startDate,
            LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Both startDate and endDate must be provided");
        }
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException(
                    "Start date cannot be after end date");
        }
    }
    private String normalizeRemarks(String remarks) {
        if (remarks == null || remarks.isBlank()) {
            return null;
        }
        return remarks.trim();
    }
    private AttendanceResponse toResponse(Attendance attendance) {
        StudentEnrollment enrollment =
                attendance.getStudentEnrollment();
        Long enrollmentId = enrollment == null
                ? null
                : enrollment.getId();
        Long academicGroupId = enrollment == null
                ? null
                : enrollment.getAcademicGroup().getId();
        return new AttendanceResponse(
                attendance.getId(),
                attendance.getStudent().getId(),
                attendance.getStudent().getName(),
                enrollmentId,
                academicGroupId,
                attendance.getAttendanceDate(),
                attendance.getStatus(),
                attendance.getRemarks(),
                attendance.getRecordedBy(),
                attendance.getRecordedAt()
        );
    }
}
