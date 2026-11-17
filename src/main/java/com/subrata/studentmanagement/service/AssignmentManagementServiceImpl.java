package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.*;
import com.subrata.studentmanagement.entity.*;
import com.subrata.studentmanagement.exception.*;
import com.subrata.studentmanagement.repository.*;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@Transactional(readOnly = true)
public class AssignmentManagementServiceImpl
        implements AssignmentManagementService {
    private final AssignmentRepository assignmentRepository;
    private final AssignmentSubmissionRepository submissionRepository;
    private final AssignmentSubmissionAttemptRepository attemptRepository;
    private final AcademicGroupSubjectRepository offeringRepository;
    private final StudentEnrollmentRepository enrollmentRepository;
    private final StudentAccountService studentAccountService;
    private final TeacherAccountService teacherAccountService;
    private final EntityManager entityManager;
    public AssignmentManagementServiceImpl(
            AssignmentRepository assignmentRepository,
            AssignmentSubmissionRepository submissionRepository,
            AssignmentSubmissionAttemptRepository attemptRepository,
            AcademicGroupSubjectRepository offeringRepository,
            StudentEnrollmentRepository enrollmentRepository,
            StudentAccountService studentAccountService,
            TeacherAccountService teacherAccountService,
            EntityManager entityManager
    ) {
        this.assignmentRepository = assignmentRepository;
        this.submissionRepository = submissionRepository;
        this.attemptRepository = attemptRepository;
        this.offeringRepository = offeringRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.studentAccountService = studentAccountService;
        this.teacherAccountService = teacherAccountService;
        this.entityManager = entityManager;
    }
    // ============================================================
    // CREATE ASSIGNMENT - ADMIN
    // ============================================================
    @Override
    @Transactional
    public AssignmentResponseDTO createAssignment(
            AssignmentRequestDTO request
    ) {
        validateAssignmentRequest(request);
        AcademicGroupSubject offering = getActiveOffering(
                request.getAcademicGroupSubjectId()
        );
        return createAssignmentFromOffering(request, offering);
    }
    // ============================================================
    // CREATE ASSIGNMENT - TEACHER
    // ============================================================
    @Override
    @Transactional
    public AssignmentResponseDTO createTeacherAssignment(
            String loginId,
            AssignmentRequestDTO request
    ) {
        validateAssignmentRequest(request);
        TeacherResponseDTO currentTeacher =
                teacherAccountService.getCurrentTeacherProfile(loginId);
        AcademicGroupSubject offering = getActiveOffering(
                request.getAcademicGroupSubjectId()
        );
        if (!offering.getTeacher().getId().equals(currentTeacher.id())) {
            throw new AssignmentOperationNotAllowedException(
                    "Teachers can create assignments only for their own subject offerings"
            );
        }
        return createAssignmentFromOffering(request, offering);
    }
    private AssignmentResponseDTO createAssignmentFromOffering(
            AssignmentRequestDTO request,
            AcademicGroupSubject offering
    ) {
        Assignment assignment = new Assignment();
        assignment.setAcademicGroup(offering.getAcademicGroup());
        assignment.setAcademicGroupSubject(offering);
        assignment.setTeacher(offering.getTeacher());
        assignment.setTitle(request.getTitle().trim());
        assignment.setDescription(request.getDescription());
        assignment.setDueAt(request.getDueAt());
        assignment.setMaxMarks(request.getMaxMarks());
        assignment.setMaxAttempts(
                request.getMaxAttempts() == null ? 3 : request.getMaxAttempts()
        );
        assignment.setStatus(AssignmentStatus.DRAFT);
        Assignment saved = assignmentRepository.save(assignment);
        entityManager.flush();
        entityManager.refresh(saved);
        return toAssignmentResponse(saved);
    }
    // ============================================================
    // GET ASSIGNMENTS
    // ============================================================
    @Override
    public List<AssignmentResponseDTO> getAllAssignments() {
        return assignmentRepository.findAll()
                .stream()
                .map(this::toAssignmentResponse)
                .toList();
    }
    @Override
    public List<AssignmentResponseDTO> getAssignmentsByAcademicGroup(
            Long academicGroupId
    ) {
        validatePositiveId(academicGroupId, "Academic group ID");
        return assignmentRepository
                .findAllByAcademicGroup_IdOrderByDueAtAsc(academicGroupId)
                .stream()
                .map(this::toAssignmentResponse)
                .toList();
    }
    @Override
    public List<AssignmentResponseDTO> getAssignmentsByTeacher(
            Long teacherId
    ) {
        validatePositiveId(teacherId, "Teacher ID");
        return assignmentRepository
                .findAllByTeacher_IdOrderByDueAtDesc(teacherId)
                .stream()
                .map(this::toAssignmentResponse)
                .toList();
    }
    @Override
    public List<AssignmentResponseDTO> getCurrentTeacherAssignments(
            String loginId
    ) {
        TeacherResponseDTO teacher =
                teacherAccountService.getCurrentTeacherProfile(loginId);
        return getAssignmentsByTeacher(teacher.id());
    }
    @Override
    public List<AssignmentResponseDTO> getCurrentStudentAssignments(
            String loginId
    ) {
        StudentResponseDTO student =
                studentAccountService.getCurrentStudentProfile(loginId);
        StudentEnrollment enrollment = enrollmentRepository
                .findByStudentIdAndStatus(
                        student.getId(),
                        StudentEnrollmentStatus.ACTIVE
                )
                .orElseThrow(() ->
                        new AssignmentOperationNotAllowedException(
                                "An active student enrollment is required"
                        )
                );
        return assignmentRepository
                .findAllByAcademicGroup_IdAndStatusOrderByDueAtAsc(
                        enrollment.getAcademicGroup().getId(),
                        AssignmentStatus.PUBLISHED
                )
                .stream()
                .map(this::toAssignmentResponse)
                .toList();
    }
    @Override
    public AssignmentResponseDTO getAssignmentById(Long assignmentId) {
        return toAssignmentResponse(getAssignment(assignmentId));
    }
    // ============================================================
    // UPDATE ASSIGNMENT
    // ============================================================
    @Override
    @Transactional
    public AssignmentResponseDTO updateAssignment(
            Long assignmentId,
            AssignmentUpdateDTO request
    ) {
        validateUpdateRequest(request);
        Assignment assignment = getAssignmentForUpdate(assignmentId);
        validateAssignmentEditable(assignment);
        applyAssignmentUpdate(assignment, request);
        Assignment updated = assignmentRepository.save(assignment);
        entityManager.flush();
        entityManager.refresh(updated);
        return toAssignmentResponse(updated);
    }
    @Override
    @Transactional
    public AssignmentResponseDTO updateTeacherAssignment(
            String loginId,
            Long assignmentId,
            AssignmentUpdateDTO request
    ) {
        validateUpdateRequest(request);
        TeacherResponseDTO teacher =
                teacherAccountService.getCurrentTeacherProfile(loginId);
        Assignment assignment = getAssignmentForUpdate(assignmentId);
        validateTeacherOwnership(assignment, teacher.id());
        validateAssignmentEditable(assignment);
        applyAssignmentUpdate(assignment, request);
        Assignment updated = assignmentRepository.save(assignment);
        entityManager.flush();
        entityManager.refresh(updated);
        return toAssignmentResponse(updated);
    }
    private void applyAssignmentUpdate(
            Assignment assignment,
            AssignmentUpdateDTO request
    ) {
        assignment.setTitle(request.getTitle().trim());
        assignment.setDescription(request.getDescription());
        assignment.setDueAt(request.getDueAt());
        assignment.setMaxMarks(request.getMaxMarks());
        if (request.getMaxAttempts() != null) {
            assignment.setMaxAttempts(request.getMaxAttempts());
        }
    }
    private void validateAssignmentEditable(Assignment assignment) {
        if (assignment.getStatus() != AssignmentStatus.DRAFT) {
            throw new AssignmentOperationNotAllowedException(
                    "Only draft assignments can be edited"
            );
        }
        if (submissionRepository.existsByAssignment_Id(
                assignment.getId())) {
            throw new AssignmentOperationNotAllowedException(
                    "Assignment details cannot be changed after submissions exist"
            );
        }
    }
    // ============================================================
    // ASSIGNMENT STATUS
    // ============================================================
    @Override
    @Transactional
    public AssignmentResponseDTO updateAssignmentStatus(
            Long assignmentId,
            AssignmentStatusUpdateDTO request
    ) {
        validateStatusRequest(request);
        Assignment assignment = getAssignmentForUpdate(assignmentId);
        changeAssignmentStatus(assignment, request.getStatus());
        Assignment updated = assignmentRepository.save(assignment);
        entityManager.flush();
        entityManager.refresh(updated);
        return toAssignmentResponse(updated);
    }
    @Override
    @Transactional
    public AssignmentResponseDTO updateTeacherAssignmentStatus(
            String loginId,
            Long assignmentId,
            AssignmentStatusUpdateDTO request
    ) {
        validateStatusRequest(request);
        TeacherResponseDTO teacher =
                teacherAccountService.getCurrentTeacherProfile(loginId);
        Assignment assignment = getAssignmentForUpdate(assignmentId);
        validateTeacherOwnership(assignment, teacher.id());
        changeAssignmentStatus(assignment, request.getStatus());
        Assignment updated = assignmentRepository.save(assignment);
        entityManager.flush();
        entityManager.refresh(updated);
        return toAssignmentResponse(updated);
    }
    private void changeAssignmentStatus(
            Assignment assignment,
            AssignmentStatus newStatus
    ) {
        if (assignment.getStatus() == newStatus) {
            return;
        }
        boolean validTransition =
                (assignment.getStatus() == AssignmentStatus.DRAFT
                        && newStatus == AssignmentStatus.PUBLISHED)
                || (assignment.getStatus() == AssignmentStatus.PUBLISHED
                        && newStatus == AssignmentStatus.CLOSED);
        if (!validTransition) {
            throw new AssignmentOperationNotAllowedException(
                    "Invalid assignment status transition from "
                            + assignment.getStatus()
                            + " to " + newStatus
            );
        }
        if (newStatus == AssignmentStatus.PUBLISHED) {
            AcademicGroupSubject offering =
                    assignment.getAcademicGroupSubject();
            if (offering == null || !offering.isActive()) {
                throw new AssignmentOperationNotAllowedException(
                        "An active subject offering is required to publish an assignment"
                );
            }
            AcademicGroup offeringGroup = offering.getAcademicGroup();
            AcademicGroup assignmentGroup = assignment.getAcademicGroup();
            if (offeringGroup == null
                    || assignmentGroup == null
                    || offeringGroup.getId() == null
                    || assignmentGroup.getId() == null
                    || !offeringGroup.getId().equals(assignmentGroup.getId())) {
                throw new AssignmentOperationNotAllowedException(
                        "The subject offering does not belong to the assignment's academic group"
                );
            }
            Teacher offeringTeacher = offering.getTeacher();
            Teacher assignmentTeacher = assignment.getTeacher();
            if (offeringTeacher == null
                    || assignmentTeacher == null
                    || offeringTeacher.getId() == null
                    || assignmentTeacher.getId() == null
                    || !offeringTeacher.getId().equals(assignmentTeacher.getId())) {
                throw new AssignmentOperationNotAllowedException(
                        "The subject offering teacher does not match the assignment teacher"
                );
            }
            validateActiveAcademicContext(assignmentGroup);
        }
        assignment.setStatus(newStatus);
    }
    // ============================================================
    // STUDENT SUBMISSION
    // ============================================================
    @Override
    @Transactional
    public AssignmentSubmissionResponseDTO submitAssignment(
            String loginId,
            Long assignmentId,
            AssignmentSubmissionRequestDTO request
    ) {
        validatePositiveId(assignmentId, "Assignment ID");
        if (request == null) {
            throw new IllegalArgumentException(
                    "Submission request is required"
            );
        }
        if ((request.getSubmissionText() == null
                || request.getSubmissionText().isBlank())
                && (request.getAttachmentReference() == null
                || request.getAttachmentReference().isBlank())) {
            throw new IllegalArgumentException(
                    "Submission text or an attachment reference is required"
            );
        }
        StudentResponseDTO student =
                studentAccountService.getCurrentStudentProfile(loginId);
        Assignment assignment = getAssignmentForUpdate(assignmentId);
        if (assignment.getStatus() != AssignmentStatus.PUBLISHED) {
            throw new AssignmentOperationNotAllowedException(
                    "Only published assignments can receive submissions"
            );
        }
        StudentEnrollment enrollment = enrollmentRepository
                .findByStudentIdAndStatusForUpdate(
                        student.getId(),
                        StudentEnrollmentStatus.ACTIVE
                )
                .orElseThrow(() ->
                        new AssignmentOperationNotAllowedException(
                                "An active student enrollment is required"
                        )
                );
        if (!enrollment.getAcademicGroup().getId()
                .equals(assignment.getAcademicGroup().getId())) {
            throw new AssignmentOperationNotAllowedException(
                    "This assignment is not assigned to your academic group"
            );
        }
        AssignmentSubmission submission = submissionRepository
                .findByAssignment_IdAndStudentEnrollment_Id(
                        assignmentId,
                        enrollment.getId()
                )
                .orElseGet(() -> {
                    AssignmentSubmission newSubmission =
                            new AssignmentSubmission();
                    newSubmission.setAssignment(assignment);
                    newSubmission.setStudentEnrollment(enrollment);
                    return submissionRepository.save(newSubmission);
                });
        submission = submissionRepository.findByIdForUpdate(
                submission.getId()
        ).orElseThrow(() ->
                new AssignmentSubmissionNotFoundException(
                        "Submission record could not be locked"
                )
        );
        AssignmentSubmissionAttempt attempt =
                new AssignmentSubmissionAttempt();
        Integer latestAttemptNumber = attemptRepository
                .findTopBySubmission_IdOrderByAttemptNumberDesc(
                        submission.getId()
                )
                .map(AssignmentSubmissionAttempt::getAttemptNumber)
                .orElse(0);
        if (latestAttemptNumber >= assignment.getMaxAttempts()) {
            throw new AssignmentOperationNotAllowedException(
                    "Maximum submission attempts reached for this assignment ("
                            + assignment.getMaxAttempts() + ")"
            );
        }
        LocalDateTime submittedAt = LocalDateTime.now();
        submittedAt = submittedAt.withNano(
                (submittedAt.getNano() / 1_000) * 1_000
        );
        attempt.setSubmittedAt(submittedAt);
        boolean submittedLate = submittedAt.isAfter(assignment.getDueAt());
        attempt.setSubmission(submission);
        attempt.setAttemptNumber(latestAttemptNumber + 1);
        attempt.setSubmissionText(request.getSubmissionText());
        attempt.setAttachmentReference(request.getAttachmentReference());
        attempt.setSubmittedLate(submittedLate);
        attempt.setStatus(
                submittedLate
                        ? AssignmentSubmissionAttemptStatus.LATE
                        : AssignmentSubmissionAttemptStatus.SUBMITTED
        );
        attemptRepository.save(attempt);
        entityManager.flush();
        return toSubmissionResponse(submission);
    }
    // ============================================================
    // SUBMISSION RETRIEVAL
    // ============================================================
    @Override
    public AssignmentSubmissionResponseDTO getSubmissionById(
            Long submissionId
    ) {
        return toSubmissionResponse(getSubmission(submissionId));
    }
    @Override
    public AssignmentSubmissionResponseDTO getCurrentStudentSubmission(
            String loginId,
            Long assignmentId
    ) {
        validatePositiveId(assignmentId, "Assignment ID");
        StudentResponseDTO student =
                studentAccountService.getCurrentStudentProfile(loginId);
        StudentEnrollment enrollment = enrollmentRepository
                .findByStudentIdAndStatus(
                        student.getId(),
                        StudentEnrollmentStatus.ACTIVE
                )
                .orElseThrow(() ->
                        new AssignmentOperationNotAllowedException(
                                "An active student enrollment is required"
                        )
                );
        AssignmentSubmission submission = submissionRepository
                .findByAssignment_IdAndStudentEnrollment_Id(
                        assignmentId,
                        enrollment.getId()
                )
                .orElseThrow(() ->
                        new AssignmentSubmissionNotFoundException(
                                "Submission not found for this assignment"
                        )
                );
        return toSubmissionResponse(submission);
    }
    @Override
    public List<AssignmentSubmissionResponseDTO> getAssignmentSubmissions(
            Long assignmentId
    ) {
        validatePositiveId(assignmentId, "Assignment ID");
        getAssignment(assignmentId);
        return submissionRepository
                .findAllByAssignment_IdOrderByCreatedAtAsc(assignmentId)
                .stream()
                .map(this::toSubmissionResponse)
                .toList();
    }
    @Override
    public List<AssignmentSubmissionResponseDTO>
    getCurrentTeacherAssignmentSubmissions(
            String loginId,
            Long assignmentId
    ) {
        TeacherResponseDTO teacher =
                teacherAccountService.getCurrentTeacherProfile(loginId);
        Assignment assignment = getAssignment(assignmentId);
        validateTeacherOwnership(assignment, teacher.id());
        return getAssignmentSubmissions(assignmentId);
    }
    // ============================================================
    // GRADING
    // ============================================================

    @Override
    @Transactional
    public AssignmentSubmissionResponseDTO gradeTeacherSubmissionAttempt(
            String loginId,
            Long attemptId,
            AssignmentGradingRequestDTO request
    ) {
        validateGradingRequest(attemptId, request);
        TeacherResponseDTO teacher =
                teacherAccountService.getCurrentTeacherProfile(loginId);
        AssignmentSubmissionAttempt attempt =
                getAttemptForUpdate(attemptId);
        Assignment assignment = attempt.getSubmission().getAssignment();
        validateTeacherOwnership(assignment, teacher.id());
        Teacher gradingTeacher = entityManager.getReference(
                Teacher.class,
                teacher.id()
        );
        gradeAttempt(attempt, request, gradingTeacher);
        return toSubmissionResponse(attempt.getSubmission());
    }
    private void gradeAttempt(
            AssignmentSubmissionAttempt attempt,
            AssignmentGradingRequestDTO request,
            Teacher gradingTeacher
    ) {
        Assignment assignment =
                attempt.getSubmission().getAssignment();
        if (attempt.getStatus() == AssignmentSubmissionAttemptStatus.GRADED) {
            throw new AssignmentOperationNotAllowedException(
                    "This submission attempt has already been graded"
            );
        }
        if (request.getMarksObtained().compareTo(BigDecimal.ZERO) < 0
                || request.getMarksObtained()
                .compareTo(assignment.getMaxMarks()) > 0) {
            throw new IllegalArgumentException(
                    "Marks obtained must be between zero and "
                            + assignment.getMaxMarks()
            );
        }
        attempt.setMarksObtained(request.getMarksObtained());
        attempt.setFeedback(request.getFeedback());
        attempt.setGradedByTeacher(gradingTeacher);
        attempt.setGradedAt(LocalDateTime.now());
        attempt.setStatus(AssignmentSubmissionAttemptStatus.GRADED);
        attemptRepository.save(attempt);
        entityManager.flush();
    }
    // ============================================================
    // ENTITY LOOKUPS AND AUTHORIZATION
    // ============================================================
    private Assignment getAssignment(Long id) {
        validatePositiveId(id, "Assignment ID");
        return assignmentRepository.findById(id)
                .orElseThrow(() ->
                        new AssignmentNotFoundException(
                                "Assignment not found with ID: " + id
                        )
                );
    }
    private Assignment getAssignmentForUpdate(Long id) {
        validatePositiveId(id, "Assignment ID");
        return assignmentRepository.findByIdForUpdate(id)
                .orElseThrow(() ->
                        new AssignmentNotFoundException(
                                "Assignment not found with ID: " + id
                        )
                );
    }
    private AssignmentSubmission getSubmission(Long id) {
        validatePositiveId(id, "Submission ID");
        return submissionRepository.findById(id)
                .orElseThrow(() ->
                        new AssignmentSubmissionNotFoundException(
                                "Submission not found with ID: " + id
                        )
                );
    }
    private AssignmentSubmissionAttempt getAttemptForUpdate(Long id) {
        validatePositiveId(id, "Attempt ID");
        return attemptRepository.findByIdForUpdate(id)
                .orElseThrow(() ->
                        new AssignmentSubmissionAttemptNotFoundException(
                                "Submission attempt not found with ID: " + id
                        )
                );
    }
    private AcademicGroupSubject getActiveOffering(Long id) {
        validatePositiveId(id, "Academic group subject ID");
        AcademicGroupSubject offering = offeringRepository
                .findByIdAndActiveTrue(id)
                .orElseThrow(() ->
                        new AcademicGroupSubjectOfferingNotFoundException(
                                "Active academic group subject offering not found with ID: "
                                        + id
                        )
                );
        validateActiveAcademicContext(offering.getAcademicGroup());
        return offering;
    }
    private void validateActiveAcademicContext(AcademicGroup group) {
        if (group == null || !group.isActive()) {
            throw new AssignmentOperationNotAllowedException(
                    "Cannot create or publish an assignment for an inactive academic group"
            );
        }
        if (group.getDepartment() == null
                || !group.getDepartment().isActive()) {
            throw new AssignmentOperationNotAllowedException(
                    "The academic group's department is inactive"
            );
        }
        if (group.getSemester() == null
                || !group.getSemester().isActive()) {
            throw new AssignmentOperationNotAllowedException(
                    "The academic group's semester is inactive"
            );
        }
        if (group.getSemester().getAcademicSession() == null
                || !group.getSemester().getAcademicSession().isActive()) {
            throw new AssignmentOperationNotAllowedException(
                    "The academic group's academic session is inactive"
            );
        }
    }
    private void validateTeacherOwnership(
            Assignment assignment,
            Long teacherId
    ) {
        if (assignment.getTeacher() == null
                || !assignment.getTeacher().getId().equals(teacherId)) {
            throw new AssignmentOperationNotAllowedException(
                    "You are not authorized to manage this assignment"
            );
        }
    }
    // ============================================================
    // VALIDATION
    // ============================================================
    private void validateAssignmentRequest(AssignmentRequestDTO request) {
        if (request == null) {
            throw new IllegalArgumentException(
                    "Assignment request is required"
            );
        }
        validatePositiveId(
                request.getAcademicGroupSubjectId(),
                "Academic group subject ID"
        );
        if (request.getTitle() == null
                || request.getTitle().isBlank()) {
            throw new IllegalArgumentException(
                    "Assignment title is required"
            );
        }
        if (request.getTitle().trim().length() > 200) {
            throw new IllegalArgumentException(
                    "Assignment title cannot exceed 200 characters"
            );
        }
        if (request.getDueAt() == null) {
            throw new IllegalArgumentException(
                    "Assignment due date and time are required"
            );
        }
        validateMaximumMarks(request.getMaxMarks());
        if (request.getMaxAttempts() != null
                && request.getMaxAttempts() <= 0) {
            throw new IllegalArgumentException(
                    "Maximum attempts must be greater than zero"
            );
        }
    }
    private void validateUpdateRequest(AssignmentUpdateDTO request) {
        if (request == null) {
            throw new IllegalArgumentException(
                    "Assignment update request is required"
            );
        }
        if (request.getTitle() == null
                || request.getTitle().isBlank()) {
            throw new IllegalArgumentException(
                    "Assignment title is required"
            );
        }
        if (request.getTitle().trim().length() > 200) {
            throw new IllegalArgumentException(
                    "Assignment title cannot exceed 200 characters"
            );
        }
        if (request.getDueAt() == null) {
            throw new IllegalArgumentException(
                    "Assignment due date and time are required"
            );
        }
        validateMaximumMarks(request.getMaxMarks());
        if (request.getMaxAttempts() != null
                && request.getMaxAttempts() <= 0) {
            throw new IllegalArgumentException(
                    "Maximum attempts must be greater than zero"
            );
        }
    }
    private void validateMaximumMarks(BigDecimal marks) {
        if (marks == null || marks.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Maximum marks must be greater than zero"
            );
        }
        if (marks.precision() > 7 || marks.scale() > 2) {
            throw new IllegalArgumentException(
                    "Maximum marks cannot exceed the database precision of 7 digits and 2 decimal places"
            );
        }
    }
    private void validateStatusRequest(
            AssignmentStatusUpdateDTO request
    ) {
        if (request == null || request.getStatus() == null) {
            throw new IllegalArgumentException(
                    "Assignment status is required"
            );
        }
    }
    private void validateGradingRequest(
            Long attemptId,
            AssignmentGradingRequestDTO request
    ) {
        validatePositiveId(attemptId, "Attempt ID");
        if (request == null || request.getMarksObtained() == null) {
            throw new IllegalArgumentException(
                    "Grading request and marks obtained are required"
            );
        }
        if (request.getMarksObtained().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Marks obtained cannot be negative"
            );
        }
        if (request.getMarksObtained().precision() > 7
                || request.getMarksObtained().scale() > 2) {
            throw new IllegalArgumentException(
                    "Marks obtained cannot exceed the database precision of 7 digits and 2 decimal places"
            );
        }
    }
    private void validatePositiveId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    fieldName + " must be a positive number"
            );
        }
    }
    // ============================================================
    // DTO CONVERSION
    // ============================================================
    private AssignmentResponseDTO toAssignmentResponse(
            Assignment assignment
    ) {
        AssignmentResponseDTO response = new AssignmentResponseDTO();
        response.setId(assignment.getId());
        response.setAcademicGroupId(
                assignment.getAcademicGroup().getId()
        );
        response.setTeacherId(assignment.getTeacher().getId());
        response.setTeacherName(assignment.getTeacher().getName());
        response.setTitle(assignment.getTitle());
        response.setDescription(assignment.getDescription());
        response.setDueAt(assignment.getDueAt());
        response.setMaxMarks(assignment.getMaxMarks());
        response.setMaxAttempts(assignment.getMaxAttempts());
        response.setStatus(assignment.getStatus());
        response.setCreatedAt(assignment.getCreatedAt());
        response.setUpdatedAt(assignment.getUpdatedAt());
        AcademicGroupSubject offering =
                assignment.getAcademicGroupSubject();
        if (offering != null) {
            response.setAcademicGroupSubjectId(offering.getId());
            response.setSubjectId(offering.getSubject().getId());
            response.setSubjectName(
                    offering.getSubject().getSubjectName()
            );
        }
        return response;
    }
    private AssignmentSubmissionResponseDTO toSubmissionResponse(
            AssignmentSubmission submission
    ) {
        AssignmentSubmissionResponseDTO response =
                new AssignmentSubmissionResponseDTO();
        response.setId(submission.getId());
        response.setAssignmentId(
                submission.getAssignment().getId()
        );
        response.setStudentEnrollmentId(
                submission.getStudentEnrollment().getId()
        );
        response.setCreatedAt(submission.getCreatedAt());
        List<AssignmentSubmissionAttemptResponseDTO> attempts =
                attemptRepository
                        .findAllBySubmission_IdOrderByAttemptNumberAsc(
                                submission.getId()
                        )
                        .stream()
                        .map(this::toAttemptResponse)
                        .toList();
        response.setAttempts(attempts);
        return response;
    }
    private AssignmentSubmissionAttemptResponseDTO toAttemptResponse(
            AssignmentSubmissionAttempt attempt
    ) {
        AssignmentSubmissionAttemptResponseDTO response =
                new AssignmentSubmissionAttemptResponseDTO();
        response.setId(attempt.getId());
        response.setSubmissionId(
                attempt.getSubmission().getId()
        );
        response.setAttemptNumber(attempt.getAttemptNumber());
        response.setSubmittedAt(attempt.getSubmittedAt());
        response.setSubmissionText(attempt.getSubmissionText());
        response.setAttachmentReference(
                attempt.getAttachmentReference()
        );
        response.setStatus(attempt.getStatus());
        response.setSubmittedLate(attempt.isSubmittedLate());
        response.setMarksObtained(attempt.getMarksObtained());
        response.setFeedback(attempt.getFeedback());
        if (attempt.getGradedByTeacher() != null) {
            response.setGradedByTeacherId(
                    attempt.getGradedByTeacher().getId()
            );
        }
        response.setGradedAt(attempt.getGradedAt());
        return response;
    }
}

