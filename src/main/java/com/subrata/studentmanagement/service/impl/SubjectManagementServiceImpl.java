package com.subrata.studentmanagement.service.impl;
import com.subrata.studentmanagement.dto.AcademicGroupSubjectRequestDTO;
import com.subrata.studentmanagement.dto.AcademicGroupSubjectResponseDTO;
import com.subrata.studentmanagement.dto.SubjectRequestDTO;
import com.subrata.studentmanagement.dto.SubjectResponseDTO;
import com.subrata.studentmanagement.entity.AcademicGroup;
import com.subrata.studentmanagement.entity.AcademicGroupSubject;
import com.subrata.studentmanagement.entity.Subject;
import com.subrata.studentmanagement.entity.Teacher;
import com.subrata.studentmanagement.exception.AcademicGroupNotFoundException;
import com.subrata.studentmanagement.exception.AcademicGroupSubjectAlreadyExistsException;
import com.subrata.studentmanagement.exception.AcademicGroupSubjectNotFoundException;
import com.subrata.studentmanagement.exception.SubjectAlreadyExistsException;
import com.subrata.studentmanagement.exception.SubjectNotFoundException;
import com.subrata.studentmanagement.exception.TeacherNotFoundException;
import com.subrata.studentmanagement.repository.AcademicGroupRepository;
import com.subrata.studentmanagement.repository.AcademicGroupSubjectRepository;
import com.subrata.studentmanagement.repository.SubjectRepository;
import com.subrata.studentmanagement.repository.TeacherRepository;
import com.subrata.studentmanagement.service.SubjectManagementService;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Locale;
@Service
@Transactional(readOnly = true)
public class SubjectManagementServiceImpl
        implements SubjectManagementService {
    private static final String SUBJECT_CODE_CONSTRAINT = "uk_subject_code";
    private static final String GROUP_SUBJECT_CONSTRAINT = "uk_group_subject";
    private final SubjectRepository subjectRepository;
    private final AcademicGroupSubjectRepository offeringRepository;
    private final AcademicGroupRepository academicGroupRepository;
    private final TeacherRepository teacherRepository;
    public SubjectManagementServiceImpl(
            SubjectRepository subjectRepository,
            AcademicGroupSubjectRepository offeringRepository,
            AcademicGroupRepository academicGroupRepository,
            TeacherRepository teacherRepository
    ) {
        this.subjectRepository = subjectRepository;
        this.offeringRepository = offeringRepository;
        this.academicGroupRepository = academicGroupRepository;
        this.teacherRepository = teacherRepository;
    }
    @Override
    @Transactional
    public SubjectResponseDTO createSubject(SubjectRequestDTO request) {
        validateSubjectRequest(request);
        String code = normalizeSubjectCode(request.subjectCode());
        ensureSubjectCodeAvailable(code, null);
        Subject subject = new Subject();
        subject.setSubjectCode(code);
        subject.setSubjectName(normalizeSubjectName(request.subjectName()));
        subject.setDescription(normalizeDescription(request.description()));
        subject.setActive(true);
        try {
            return toSubjectResponse(
                    subjectRepository.saveAndFlush(subject)
            );
        } catch (DataIntegrityViolationException ex) {
            if (hasConstraint(ex, SUBJECT_CODE_CONSTRAINT)) {
                throw new SubjectAlreadyExistsException(
                        "Subject code already exists: " + code
                );
            }
            throw ex;
        }
    }
    @Override
    public List<SubjectResponseDTO> getAllSubjects() {
        return subjectRepository.findAllByOrderBySubjectNameAsc()
                .stream()
                .map(this::toSubjectResponse)
                .toList();
    }
    @Override
    public List<SubjectResponseDTO> getActiveSubjects() {
        return subjectRepository.findByActiveTrueOrderBySubjectNameAsc()
                .stream()
                .map(this::toSubjectResponse)
                .toList();
    }
    @Override
    public SubjectResponseDTO getSubjectById(Long id) {
        return toSubjectResponse(findSubject(id));
    }
    @Override
    @Transactional
    public SubjectResponseDTO updateSubject(
            Long id,
            SubjectRequestDTO request
    ) {
        validateSubjectRequest(request);
        Subject subject = findSubjectForUpdate(id);
        String code = normalizeSubjectCode(request.subjectCode());
        ensureSubjectCodeAvailable(code, id);
        subject.setSubjectCode(code);
        subject.setSubjectName(normalizeSubjectName(request.subjectName()));
        subject.setDescription(normalizeDescription(request.description()));
        try {
            return toSubjectResponse(
                    subjectRepository.saveAndFlush(subject)
            );
        } catch (DataIntegrityViolationException ex) {
            if (hasConstraint(ex, SUBJECT_CODE_CONSTRAINT)) {
                throw new SubjectAlreadyExistsException(
                        "Subject code already exists: " + code
                );
            }
            throw ex;
        }
    }
    @Override
    @Transactional
    public SubjectResponseDTO updateSubjectStatus(
            Long id,
            boolean active
    ) {
        Subject subject = findSubjectForUpdate(id);
        if (!active
                && offeringRepository.existsBySubject_IdAndActiveTrue(id)) {
            throw new IllegalArgumentException(
                    "The subject cannot be deactivated while active "
                            + "academic-group offerings use it."
            );
        }
        subject.setActive(active);
        return toSubjectResponse(subjectRepository.saveAndFlush(subject));
    }
    @Override
    @Transactional
    public AcademicGroupSubjectResponseDTO assignSubjectToAcademicGroup(
            AcademicGroupSubjectRequestDTO request
    ) {
        validateOfferingRequest(request);
        AcademicGroup group = academicGroupRepository
                .findByIdForUpdate(request.academicGroupId())
                .orElseThrow(() -> new AcademicGroupNotFoundException(
                        "Academic Group not found with ID: "
                                + request.academicGroupId()
                ));
        Subject subject = findSubjectForUpdate(request.subjectId());
        Teacher teacher = teacherRepository.findByIdForUpdate(request.teacherId())
                .orElseThrow(() -> new TeacherNotFoundException(
                        "Teacher not found with ID: " + request.teacherId()
                ));
        validateActiveOfferingReferences(group, subject, teacher);
        validateTeacherDepartment(group, teacher);
        if (offeringRepository.existsByAcademicGroup_IdAndSubject_Id(
                group.getId(),
                subject.getId()
        )) {
            throw new AcademicGroupSubjectAlreadyExistsException(
                    "Subject ID " + subject.getId()
                            + " is already assigned to Academic Group ID "
                            + group.getId() + "."
            );
        }
        AcademicGroupSubject offering = new AcademicGroupSubject();
        offering.setAcademicGroup(group);
        offering.setSubject(subject);
        offering.setTeacher(teacher);
        offering.setActive(true);
        try {
            return toOfferingResponse(
                    offeringRepository.saveAndFlush(offering)
            );
        } catch (DataIntegrityViolationException ex) {
            if (hasConstraint(ex, GROUP_SUBJECT_CONSTRAINT)) {
                throw new AcademicGroupSubjectAlreadyExistsException(
                        "This subject is already assigned to the academic group."
                );
            }
            throw ex;
        }
    }
    @Override
    public List<AcademicGroupSubjectResponseDTO> getAcademicGroupSubjects(
            Long academicGroupId
    ) {
        validateId(academicGroupId, "Academic Group");
        if (!academicGroupRepository.existsById(academicGroupId)) {
            throw new AcademicGroupNotFoundException(
                    "Academic Group not found with ID: " + academicGroupId
            );
        }
        return offeringRepository
                .findByAcademicGroup_IdOrderBySubject_SubjectNameAsc(
                        academicGroupId
                )
                .stream()
                .map(this::toOfferingResponse)
                .toList();
    }
    @Override
    public List<AcademicGroupSubjectResponseDTO>
    getActiveAcademicGroupSubjects(Long academicGroupId) {
        validateId(academicGroupId, "Academic Group");
        if (!academicGroupRepository.existsById(academicGroupId)) {
            throw new AcademicGroupNotFoundException(
                    "Academic Group not found with ID: " + academicGroupId
            );
        }
        return offeringRepository
                .findByAcademicGroup_IdAndActiveTrueOrderBySubject_SubjectNameAsc(
                        academicGroupId
                )
                .stream()
                .map(this::toOfferingResponse)
                .toList();
    }
    @Override
    public List<AcademicGroupSubjectResponseDTO>
    getTeacherSubjectAssignments(Long teacherId) {
        validateId(teacherId, "Teacher");
        if (!teacherRepository.existsById(teacherId)) {
            throw new TeacherNotFoundException(
                    "Teacher not found with ID: " + teacherId
            );
        }
        return offeringRepository
                .findByTeacher_IdAndActiveTrueOrderByAcademicGroup_IdAsc(
                        teacherId
                )
                .stream()
                .map(this::toOfferingResponse)
                .toList();
    }
    @Override
    @Transactional
    public AcademicGroupSubjectResponseDTO updateAcademicGroupSubjectStatus(
            Long offeringId,
            boolean active
    ) {
        validateId(offeringId, "Academic Group Subject");
        AcademicGroupSubject offering = offeringRepository.findByIdForUpdate(offeringId)
                .orElseThrow(() ->
                        new AcademicGroupSubjectNotFoundException(
                                "Academic Group Subject not found with ID: "
                                        + offeringId
                        )
                );
        if (active) {
            Subject lockedSubject = subjectRepository
                    .findByIdForUpdate(offering.getSubject().getId())
                    .orElseThrow(() -> new SubjectNotFoundException(
                            "Subject not found with ID: "
                                    + offering.getSubject().getId()
                    ));
            offering.setSubject(lockedSubject);
            Teacher lockedTeacher = teacherRepository
                    .findByIdForUpdate(offering.getTeacher().getId())
                    .orElseThrow(() -> new TeacherNotFoundException(
                            "Teacher not found with ID: "
                                    + offering.getTeacher().getId()
                    ));
            offering.setTeacher(lockedTeacher);
            validateActiveOfferingReferences(
                    offering.getAcademicGroup(),
                    offering.getSubject(),
                    lockedTeacher
            );
            validateTeacherDepartment(
                    offering.getAcademicGroup(),
                    offering.getTeacher()
            );
        }
        offering.setActive(active);
        return toOfferingResponse(
                offeringRepository.saveAndFlush(offering)
        );
    }
    private Subject findSubject(Long id) {
        validateId(id, "Subject");
        return subjectRepository.findById(id)
                .orElseThrow(() -> new SubjectNotFoundException(
                        "Subject not found with ID: " + id
                ));
    }
    private Subject findSubjectForUpdate(Long id) {
        validateId(id, "Subject");
        return subjectRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new SubjectNotFoundException(
                        "Subject not found with ID: " + id
                ));
    }
    private void validateSubjectRequest(SubjectRequestDTO request) {
        if (request == null) {
            throw new IllegalArgumentException(
                    "Subject request cannot be null."
            );
        }
    }
    private void validateOfferingRequest(
            AcademicGroupSubjectRequestDTO request
    ) {
        if (request == null) {
            throw new IllegalArgumentException(
                    "Academic Group Subject request cannot be null."
            );
        }
        validateId(request.academicGroupId(), "Academic Group");
        validateId(request.subjectId(), "Subject");
        validateId(request.teacherId(), "Teacher");
    }
    private void validateId(Long id, String field) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    field + " ID must be a positive number."
            );
        }
    }
    private void validateActiveOfferingReferences(
            AcademicGroup group,
            Subject subject,
            Teacher teacher
    ) {
        if (!group.isActive()) {
            throw new IllegalArgumentException(
                    "An inactive academic group cannot receive an active subject offering."
            );
        }
        if (!group.getDepartment().isActive()) {
            throw new IllegalArgumentException(
                    "The academic group's department is inactive."
            );
        }
        if (!group.getSemester().isActive()) {
            throw new IllegalArgumentException(
                    "The academic group's semester is inactive."
            );
        }
        if (!group.getSemester().getAcademicSession().isActive()) {
            throw new IllegalArgumentException(
                    "The academic group's academic session is inactive."
            );
        }
        if (!subject.isActive()) {
            throw new IllegalArgumentException(
                    "An inactive subject cannot be assigned to an academic group."
            );
        }
        if (!teacher.isActive()) {
            throw new IllegalArgumentException(
                    "An inactive teacher cannot receive a subject assignment."
            );
        }
    }
    private void validateTeacherDepartment(
            AcademicGroup group,
            Teacher teacher
    ) {
        if (teacher.getDepartmentRecord() == null
                || !teacher.getDepartmentRecord().getId()
                .equals(group.getDepartment().getId())) {
            throw new IllegalArgumentException(
                    "The teacher must belong to the same department "
                            + "as the academic group."
            );
        }
    }
    private String normalizeSubjectCode(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Subject code cannot be empty."
            );
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (normalized.length() > 30) {
            throw new IllegalArgumentException(
                    "Subject code cannot exceed 30 characters."
            );
        }
        return normalized;
    }
    private String normalizeSubjectName(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Subject name cannot be empty."
            );
        }
        String normalized = value.trim();
        if (normalized.length() > 150) {
            throw new IllegalArgumentException(
                    "Subject name cannot exceed 150 characters."
            );
        }
        return normalized;
    }
    private String normalizeDescription(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }
    private void ensureSubjectCodeAvailable(
            String code,
            Long currentSubjectId
    ) {
        subjectRepository.findBySubjectCodeIgnoreCase(code)
                .ifPresent(existing -> {
                    if (currentSubjectId == null
                            || !existing.getId().equals(currentSubjectId)) {
                        throw new SubjectAlreadyExistsException(
                                "Subject code already exists: " + code
                        );
                    }
                });
    }
    private boolean hasConstraint(
            Throwable exception,
            String expectedConstraint
    ) {
        Throwable current = exception;
        while (current != null) {
            if (current instanceof ConstraintViolationException violation) {
                String actual = violation.getConstraintName();
                if (actual != null
                        && actual.equalsIgnoreCase(expectedConstraint)) {
                    return true;
                }
            }
            current = current.getCause();
        }
        return false;
    }
    private SubjectResponseDTO toSubjectResponse(Subject subject) {
        return new SubjectResponseDTO(
                subject.getId(),
                subject.getSubjectCode(),
                subject.getSubjectName(),
                subject.getDescription(),
                subject.isActive(),
                subject.getCreatedAt(),
                subject.getUpdatedAt()
        );
    }
    private AcademicGroupSubjectResponseDTO toOfferingResponse(
            AcademicGroupSubject offering
    ) {
        AcademicGroup group = offering.getAcademicGroup();
        Subject subject = offering.getSubject();
        Teacher teacher = offering.getTeacher();
        return new AcademicGroupSubjectResponseDTO(
                offering.getId(),
                group.getId(),
                group.getDepartment().getDepartmentCode(),
                group.getSemester().getSemesterNumber(),
                subject.getId(),
                subject.getSubjectCode(),
                subject.getSubjectName(),
                teacher.getId(),
                teacher.getName(),
                offering.isActive(),
                offering.getCreatedAt(),
                offering.getUpdatedAt()
        );
    }
}