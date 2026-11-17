package com.subrata.studentmanagement.service.impl;
import com.subrata.studentmanagement.dto.StudentEnrollmentRequestDTO;
import com.subrata.studentmanagement.dto.StudentEnrollmentResponseDTO;
import com.subrata.studentmanagement.entity.AcademicGroup;
import com.subrata.studentmanagement.entity.AcademicSession;
import com.subrata.studentmanagement.entity.Department;
import com.subrata.studentmanagement.entity.Semester;
import com.subrata.studentmanagement.entity.Student;
import com.subrata.studentmanagement.entity.StudentEnrollment;
import com.subrata.studentmanagement.entity.StudentEnrollmentStatus;
import com.subrata.studentmanagement.exception.AcademicGroupNotFoundException;
import com.subrata.studentmanagement.exception.AcademicSessionNotFoundException;
import com.subrata.studentmanagement.exception.SemesterNotFoundException;
import com.subrata.studentmanagement.exception.StudentAlreadyEnrolledException;
import com.subrata.studentmanagement.exception.StudentEnrollmentNotFoundException;
import com.subrata.studentmanagement.exception.StudentNotFoundException;
import com.subrata.studentmanagement.repository.AcademicGroupRepository;
import com.subrata.studentmanagement.repository.AcademicSessionRepository;
import com.subrata.studentmanagement.repository.SemesterRepository;
import com.subrata.studentmanagement.repository.StudentEnrollmentRepository;
import com.subrata.studentmanagement.repository.StudentRepository;
import com.subrata.studentmanagement.service.AcademicActivationLockService;
import com.subrata.studentmanagement.service.StudentEnrollmentService;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
@Service
@Transactional(readOnly = true)
public class StudentEnrollmentServiceImpl
        implements StudentEnrollmentService {
    private static final String ACTIVE_ENROLLMENT_CONSTRAINT =
            "uk_student_enrollment_active_student";
    private final StudentEnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final AcademicGroupRepository academicGroupRepository;
    private final AcademicSessionRepository academicSessionRepository;
    private final SemesterRepository semesterRepository;
    private final AcademicActivationLockService activationLockService;
    private final EntityManager entityManager;
    public StudentEnrollmentServiceImpl(
            StudentEnrollmentRepository enrollmentRepository,
            StudentRepository studentRepository,
            AcademicGroupRepository academicGroupRepository,
            AcademicSessionRepository academicSessionRepository,
            SemesterRepository semesterRepository,
            AcademicActivationLockService activationLockService,
            EntityManager entityManager
    ) {
        this.enrollmentRepository = enrollmentRepository;
        this.studentRepository = studentRepository;
        this.academicGroupRepository = academicGroupRepository;
        this.academicSessionRepository = academicSessionRepository;
        this.semesterRepository = semesterRepository;
        this.activationLockService = activationLockService;
        this.entityManager = entityManager;
    }
    @Override
    @Transactional
    public StudentEnrollmentResponseDTO createEnrollment(
            StudentEnrollmentRequestDTO request
    ) {
        if (request == null) {
            throw new IllegalArgumentException(
                    "Enrollment request is required"
            );
        }
        if (request.studentId() == null || request.academicGroupId() == null
                || request.enrollmentDate() == null) {
            throw new IllegalArgumentException(
                    "Student ID, academic group ID and enrollment date are required"
            );
        }
        // Initial read obtains the session and semester IDs.
        AcademicGroup initialGroup = academicGroupRepository
                .findById(request.academicGroupId())
                .orElseThrow(() -> new AcademicGroupNotFoundException(
                        "Academic group not found with ID: "
                                + request.academicGroupId()
                ));
        Long sessionId = initialGroup.getSemester()
                .getAcademicSession().getId();
        Long semesterId = initialGroup.getSemester().getId();
        // Consistent lock order with academic activation operations.
        activationLockService.acquireActivationLock();
        AcademicSession session = academicSessionRepository
                .findByIdForUpdate(sessionId)
                .orElseThrow(() -> new AcademicSessionNotFoundException(
                        "Academic session not found with ID: " + sessionId
                ));
        Semester semester = semesterRepository
                .findByIdForUpdate(semesterId)
                .orElseThrow(() -> new SemesterNotFoundException(
                        "Semester not found with ID: " + semesterId
                ));
        AcademicGroup group = academicGroupRepository
                .findByIdForUpdate(request.academicGroupId())
                .orElseThrow(() -> new AcademicGroupNotFoundException(
                        "Academic group not found with ID: "
                                + request.academicGroupId()
                ));
        // Ensure the group was not moved to another semester while locking.
        if (!group.getSemester().getId().equals(semesterId)) {
            throw new IllegalArgumentException(
                    "Academic group semester changed during enrollment. Please retry."
            );
        }
        Department department = group.getDepartment();
        if (!session.isActive()) {
            throw new IllegalArgumentException(
                    "Cannot enroll students in an inactive academic session"
            );
        }
        if (!semester.isActive()) {
            throw new IllegalArgumentException(
                    "Cannot enroll students in an inactive semester"
            );
        }
        if (!group.isActive()) {
            throw new IllegalArgumentException(
                    "Cannot enroll students in an inactive academic group"
            );
        }
        if (!department.isActive()) {
            throw new IllegalArgumentException(
                    "Cannot enroll students in an inactive department"
            );
        }
        if (!semester.getAcademicSession().getId().equals(sessionId)) {
            throw new IllegalArgumentException(
                    "Academic group semester does not belong to the expected session"
            );
        }
        if (request.enrollmentDate().isBefore(semester.getStartDate())
                || request.enrollmentDate().isAfter(semester.getEndDate())) {
            throw new IllegalArgumentException(
                    "Enrollment date must be within the semester date range"
            );
        }
        Student student = studentRepository
                .findById(request.studentId())
                .orElseThrow(() -> new StudentNotFoundException(
                        "Student not found with ID: " + request.studentId()
                ));
        // The activation lock serializes enrollment creation operations.
        if (enrollmentRepository.existsByStudentIdAndStatus(
                student.getId(),
                StudentEnrollmentStatus.ACTIVE
        )) {
            throw new StudentAlreadyEnrolledException(
                    "Student already has an active enrollment"
            );
        }
        StudentEnrollment enrollment = new StudentEnrollment();
        enrollment.setStudent(student);
        enrollment.setAcademicGroup(group);
        enrollment.setEnrollmentDate(request.enrollmentDate());
        enrollment.setStatus(StudentEnrollmentStatus.ACTIVE);
        StudentEnrollment saved;
        try {
            saved = enrollmentRepository.saveAndFlush(enrollment);
        } catch (DataIntegrityViolationException ex) {
            if (isConstraintViolation(ex, ACTIVE_ENROLLMENT_CONSTRAINT)) {
                throw new StudentAlreadyEnrolledException(
                        "Student already has an active enrollment"
                );
            }
            throw ex;
        }
        // created_at is generated by the database.
        entityManager.refresh(saved);
        return toResponseDTO(saved);
    }
    @Override
    public StudentEnrollmentResponseDTO getEnrollmentById(
            Long enrollmentId
    ) {
        return toResponseDTO(findEnrollment(enrollmentId));
    }
    @Override
    public List<StudentEnrollmentResponseDTO> getStudentEnrollmentHistory(
            Long studentId
    ) {
        if (!studentRepository.existsById(studentId)) {
            throw new StudentNotFoundException(
                    "Student not found with ID: " + studentId
            );
        }
        return enrollmentRepository
                .findAllByStudentIdOrderByEnrollmentDateDesc(studentId)
                .stream()
                .map(this::toResponseDTO)
                .toList();
    }
    @Override
    public List<StudentEnrollmentResponseDTO> getGroupEnrollments(
            Long academicGroupId
    ) {
        if (!academicGroupRepository.existsById(academicGroupId)) {
            throw new AcademicGroupNotFoundException(
                    "Academic group not found with ID: " + academicGroupId
            );
        }
        return enrollmentRepository
                .findAllByAcademicGroupIdOrderByEnrollmentDateDesc(
                        academicGroupId
                )
                .stream()
                .map(this::toResponseDTO)
                .toList();
    }
    @Override
    @Transactional
    public StudentEnrollmentResponseDTO updateEnrollmentStatus(
            Long enrollmentId,
            StudentEnrollmentStatus status
    ) {
        if (status == null) {
            throw new IllegalArgumentException(
                    "Enrollment status is required"
            );
        }
        if (status == StudentEnrollmentStatus.ACTIVE) {
            throw new IllegalArgumentException(
                    "An existing enrollment cannot be reactivated. "
                            + "Create a new enrollment instead."
            );
        }
        StudentEnrollment enrollment = enrollmentRepository
                .findByIdForUpdate(enrollmentId)
                .orElseThrow(() -> new StudentEnrollmentNotFoundException(
                        "Enrollment not found with ID: " + enrollmentId
                ));
        if (enrollment.getStatus() != StudentEnrollmentStatus.ACTIVE) {
            throw new IllegalArgumentException(
                    "Only active enrollments can be completed or withdrawn"
            );
        }
        enrollment.setStatus(status);
        return toResponseDTO(enrollmentRepository.save(enrollment));
    }
    private boolean isConstraintViolation(
            Throwable exception,
            String expectedConstraintName
    ) {
        Throwable current = exception;
        while (current != null) {
            if (current instanceof ConstraintViolationException violation) {
                String constraintName = violation.getConstraintName();
                if (constraintName != null
                        && constraintName.equalsIgnoreCase(expectedConstraintName)) {
                    return true;
                }
            }
            current = current.getCause();
        }
        return false;
    }
    private StudentEnrollment findEnrollment(Long enrollmentId) {
        return enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new StudentEnrollmentNotFoundException(
                        "Enrollment not found with ID: " + enrollmentId
                ));
    }
    private StudentEnrollmentResponseDTO toResponseDTO(
            StudentEnrollment enrollment
    ) {
        Student student = enrollment.getStudent();
        AcademicGroup group = enrollment.getAcademicGroup();
        Department department = group.getDepartment();
        Semester semester = group.getSemester();
        return new StudentEnrollmentResponseDTO(
                enrollment.getId(),
                student.getId(),
                student.getName(),
                student.getEmail(),
                group.getId(),
                department.getDepartmentCode(),
                department.getDepartmentName(),
                semester.getSemesterNumber(),
                semester.getSemesterName(),
                enrollment.getEnrollmentDate(),
                enrollment.getStatus(),
                enrollment.getCreatedAt()
        );
    }
}