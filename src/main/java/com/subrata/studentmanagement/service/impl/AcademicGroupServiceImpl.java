package com.subrata.studentmanagement.service.impl;
import com.subrata.studentmanagement.dto.AcademicGroupRequestDTO;
import com.subrata.studentmanagement.dto.AcademicGroupResponseDTO;
import com.subrata.studentmanagement.entity.AcademicGroup;
import com.subrata.studentmanagement.entity.Department;
import com.subrata.studentmanagement.entity.Semester;
import com.subrata.studentmanagement.entity.Teacher;
import com.subrata.studentmanagement.exception.AcademicGroupAlreadyExistsException;
import com.subrata.studentmanagement.exception.AcademicGroupNotFoundException;
import com.subrata.studentmanagement.exception.AcademicGroupInUseException;
import com.subrata.studentmanagement.exception.ClassTeacherAlreadyAssignedException;
import com.subrata.studentmanagement.exception.DepartmentNotFoundException;
import com.subrata.studentmanagement.exception.SemesterNotFoundException;
import com.subrata.studentmanagement.exception.TeacherNotFoundException;
import com.subrata.studentmanagement.repository.AcademicGroupRepository;
import com.subrata.studentmanagement.repository.StudentEnrollmentRepository;
import com.subrata.studentmanagement.repository.AcademicGroupSubjectRepository;
import com.subrata.studentmanagement.repository.AssignmentRepository;
import com.subrata.studentmanagement.repository.DepartmentRepository;
import com.subrata.studentmanagement.repository.SemesterRepository;
import com.subrata.studentmanagement.repository.TeacherRepository;
import com.subrata.studentmanagement.service.AcademicGroupService;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Set;
import java.util.Objects;
@Service
@Transactional(readOnly = true)
public class AcademicGroupServiceImpl implements AcademicGroupService {
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id",
            "active"
    );
    private static final String DEPARTMENT_SEMESTER_CONSTRAINT =
            "uk_academic_group_department_semester";
    private static final String CLASS_TEACHER_CONSTRAINT =
            "uk_academic_group_class_teacher";
    private final AcademicGroupRepository academicGroupRepository;
    private final DepartmentRepository departmentRepository;
    private final SemesterRepository semesterRepository;
    private final TeacherRepository teacherRepository;
    private final StudentEnrollmentRepository studentEnrollmentRepository;
    private final AcademicGroupSubjectRepository academicGroupSubjectRepository;
    private final AssignmentRepository assignmentRepository;
    public AcademicGroupServiceImpl(
            AcademicGroupRepository academicGroupRepository,
            DepartmentRepository departmentRepository,
            SemesterRepository semesterRepository,
            TeacherRepository teacherRepository,
            StudentEnrollmentRepository studentEnrollmentRepository,
            AcademicGroupSubjectRepository academicGroupSubjectRepository,
            AssignmentRepository assignmentRepository
    ) {
        this.academicGroupRepository = academicGroupRepository;
        this.departmentRepository = departmentRepository;
        this.semesterRepository = semesterRepository;
        this.teacherRepository = teacherRepository;
        this.studentEnrollmentRepository = studentEnrollmentRepository;
        this.academicGroupSubjectRepository = academicGroupSubjectRepository;
        this.assignmentRepository = assignmentRepository;
    }
    @Override
    @Transactional
    public AcademicGroupResponseDTO createAcademicGroup(
            AcademicGroupRequestDTO request
    ) {
        validateRequest(request);
        Department department = findDepartmentById(
                request.departmentId()
        );
        Semester semester = findSemesterById(
                request.semesterId()
        );
        validateActiveParents(department, semester);
        ensureDepartmentSemesterCombinationAvailable(
                department.getId(),
                semester.getId(),
                null
        );
        AcademicGroup academicGroup = new AcademicGroup();
        academicGroup.setDepartment(department);
        academicGroup.setSemester(semester);
        academicGroup.setClassTeacher(null);
        academicGroup.setActive(true);
        return saveAcademicGroup(academicGroup);
    }
    @Override
    public Page<AcademicGroupResponseDTO> getAllAcademicGroups(
            int page,
            int size,
            String sortBy,
            String direction
    ) {
        Pageable pageable = createPageable(
                page,
                size,
                sortBy,
                direction
        );
        return academicGroupRepository.findAll(pageable)
                .map(this::toResponseDTO);
    }
    @Override
    public AcademicGroupResponseDTO getAcademicGroupById(Long id) {
        return toResponseDTO(findAcademicGroupById(id));
    }
    @Override
    @Transactional
    public AcademicGroupResponseDTO updateAcademicGroup(
            Long id,
            AcademicGroupRequestDTO request
    ) {
        validateId(id, "Academic Group");
        validateRequest(request);
        AcademicGroup academicGroup = findAcademicGroupForUpdate(id);
        Department department = findDepartmentById(
                request.departmentId()
        );
        Semester semester = findSemesterById(
                request.semesterId()
        );
        if (academicGroup.isActive()) {
            validateActiveParents(department, semester);
        }
        boolean departmentChanged = !Objects.equals(
                academicGroup.getDepartment().getId(), department.getId()
        );
        boolean semesterChanged = !Objects.equals(
                academicGroup.getSemester().getId(), semester.getId()
        );
        if ((departmentChanged || semesterChanged)
                && hasDependentRecords(academicGroup.getId())) {
            throw new AcademicGroupInUseException(
                    "Academic group department or semester cannot be changed "
                            + "because the group already has enrollments, "
                            + "subject offerings, or assignments."
            );
        }
        ensureDepartmentSemesterCombinationAvailable(
                department.getId(),
                semester.getId(),
                id
        );
        academicGroup.setDepartment(department);
        academicGroup.setSemester(semester);
        return saveAcademicGroup(academicGroup);
    }
    @Override
    @Transactional
    public AcademicGroupResponseDTO assignClassTeacher(
            Long academicGroupId,
            Long teacherId
    ) {
        validateId(academicGroupId, "Academic Group");
        AcademicGroup academicGroup =
                findAcademicGroupForUpdate(academicGroupId);
        if (teacherId == null) {
            academicGroup.setClassTeacher(null);
            return toResponseDTO(
                    academicGroupRepository.saveAndFlush(academicGroup)
            );
        }
        validateId(teacherId, "Teacher");
        Teacher teacher = teacherRepository.findByIdForUpdate(teacherId)
                .orElseThrow(() -> new TeacherNotFoundException(
                        "Teacher not found with ID: " + teacherId
                ));
        if (!teacher.isActive()) {
            throw new IllegalArgumentException(
                    "An inactive teacher cannot be assigned as class teacher."
            );
        }
        academicGroupRepository.findByClassTeacherId(teacherId)
                .ifPresent(existingGroup -> {
                    if (!existingGroup.getId().equals(academicGroupId)) {
                        throw new ClassTeacherAlreadyAssignedException(
                                "Teacher with ID " + teacherId
                                        + " is already assigned to Academic "
                                        + "Group " + existingGroup.getId() + "."
                        );
                    }
                });
        academicGroup.setClassTeacher(teacher);
        try {
            return toResponseDTO(
                    academicGroupRepository.saveAndFlush(academicGroup)
            );
        } catch (DataIntegrityViolationException ex) {
            if (isConstraintViolation(
                    ex,
                    CLASS_TEACHER_CONSTRAINT
            )) {
                throw new ClassTeacherAlreadyAssignedException(
                        "Teacher with ID " + teacherId
                                + " is already assigned to another Academic "
                                + "Group."
                );
            }
            throw ex;
        }
    }
    @Override
    @Transactional
    public AcademicGroupResponseDTO updateAcademicGroupStatus(
            Long id,
            boolean active
    ) {
        validateId(id, "Academic Group");
        AcademicGroup academicGroup = findAcademicGroupForUpdate(id);
        if (active) {
            validateActiveParents(
                    academicGroup.getDepartment(),
                    academicGroup.getSemester()
            );
        }
        academicGroup.setActive(active);
        return toResponseDTO(
                academicGroupRepository.saveAndFlush(academicGroup)
        );
    }
    @Override
    public Page<AcademicGroupResponseDTO> getAcademicGroupsByDepartment(
            Long departmentId,
            int page,
            int size,
            String sortBy,
            String direction
    ) {
        validateId(departmentId, "Department");
        findDepartmentById(departmentId);
        Pageable pageable = createPageable(
                page,
                size,
                sortBy,
                direction
        );
        return academicGroupRepository
                .findByDepartmentId(departmentId, pageable)
                .map(this::toResponseDTO);
    }
    @Override
    public Page<AcademicGroupResponseDTO> getAcademicGroupsBySemester(
            Long semesterId,
            int page,
            int size,
            String sortBy,
            String direction
    ) {
        validateId(semesterId, "Semester");
        findSemesterById(semesterId);
        Pageable pageable = createPageable(
                page,
                size,
                sortBy,
                direction
        );
        return academicGroupRepository
                .findBySemesterId(semesterId, pageable)
                .map(this::toResponseDTO);
    }
    private boolean hasDependentRecords(Long academicGroupId) {
        return studentEnrollmentRepository.existsByAcademicGroup_Id(academicGroupId)
                || academicGroupSubjectRepository.existsByAcademicGroup_Id(academicGroupId)
                || assignmentRepository.existsByAcademicGroup_Id(academicGroupId);
    }
    private AcademicGroup findAcademicGroupById(Long id) {
        validateId(id, "Academic Group");
        return academicGroupRepository.findById(id)
                .orElseThrow(() -> new AcademicGroupNotFoundException(
                        "Academic Group not found with ID: " + id
                ));
    }
    private AcademicGroup findAcademicGroupForUpdate(Long id) {
        return academicGroupRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new AcademicGroupNotFoundException(
                        "Academic Group not found with ID: " + id
                ));
    }
    private Department findDepartmentById(Long id) {
        validateId(id, "Department");
        return departmentRepository.findById(id)
                .orElseThrow(() -> new DepartmentNotFoundException(
                        "Department not found with ID: " + id
                ));
    }
    private Semester findSemesterById(Long id) {
        validateId(id, "Semester");
        return semesterRepository.findById(id)
                .orElseThrow(() -> new SemesterNotFoundException(
                        "Semester not found with ID: " + id
                ));
    }
    private void validateRequest(AcademicGroupRequestDTO request) {
        if (request == null) {
            throw new IllegalArgumentException(
                    "Academic Group request cannot be null."
            );
        }
        validateId(request.departmentId(), "Department");
        validateId(request.semesterId(), "Semester");
    }
    private void validateId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    fieldName + " ID must be a positive number."
            );
        }
    }
    private void validateActiveParents(
            Department department,
            Semester semester
    ) {
        if (!department.isActive()) {
            throw new IllegalArgumentException(
                    "An Academic Group cannot be active when its Department "
                            + "is inactive."
            );
        }
        if (!semester.isActive()) {
            throw new IllegalArgumentException(
                    "An Academic Group cannot be active when its Semester "
                            + "is inactive."
            );
        }
    }
    private void ensureDepartmentSemesterCombinationAvailable(
            Long departmentId,
            Long semesterId,
            Long currentAcademicGroupId
    ) {
        academicGroupRepository
                .findByDepartmentIdAndSemesterId(
                        departmentId,
                        semesterId
                )
                .ifPresent(existingGroup -> {
                    if (currentAcademicGroupId == null
                            || !existingGroup.getId().equals(
                                    currentAcademicGroupId
                            )) {
                        throw new AcademicGroupAlreadyExistsException(
                                "An Academic Group already exists for "
                                        + "Department ID " + departmentId
                                        + " and Semester ID " + semesterId
                                        + "."
                        );
                    }
                });
    }
    private AcademicGroupResponseDTO saveAcademicGroup(
            AcademicGroup academicGroup
    ) {
        try {
            return toResponseDTO(
                    academicGroupRepository.saveAndFlush(academicGroup)
            );
        } catch (DataIntegrityViolationException ex) {
            if (isConstraintViolation(
                    ex,
                    DEPARTMENT_SEMESTER_CONSTRAINT
            )) {
                throw new AcademicGroupAlreadyExistsException(
                        "An Academic Group already exists for this "
                                + "Department and Semester combination."
                );
            }
            throw ex;
        }
    }
    private Pageable createPageable(
            int page,
            int size,
            String sortBy,
            String direction
    ) {
        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative."
            );
        }
        if (size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 100."
            );
        }
        if (sortBy == null || !ALLOWED_SORT_FIELDS.contains(sortBy)) {
            throw new IllegalArgumentException(
                    "Invalid sort field. Allowed fields: "
                            + ALLOWED_SORT_FIELDS
            );
        }
        if (direction == null
                || !(direction.equalsIgnoreCase("asc")
                || direction.equalsIgnoreCase("desc"))) {
            throw new IllegalArgumentException(
                    "Sort direction must be either 'asc' or 'desc'."
            );
        }
        return PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.fromString(direction), sortBy)
        );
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
                        && constraintName.equalsIgnoreCase(
                                expectedConstraintName
                        )) {
                    return true;
                }
            }
            current = current.getCause();
        }
        return false;
    }
    private AcademicGroupResponseDTO toResponseDTO(
            AcademicGroup academicGroup
    ) {
        Department department = academicGroup.getDepartment();
        Semester semester = academicGroup.getSemester();
        Teacher teacher = academicGroup.getClassTeacher();
        return new AcademicGroupResponseDTO(
                academicGroup.getId(),
                department.getId(),
                department.getDepartmentCode(),
                department.getDepartmentName(),
                semester.getId(),
                semester.getSemesterNumber(),
                semester.getSemesterName(),
                teacher == null ? null : teacher.getId(),
                teacher == null ? null : teacher.getName(),
                teacher == null ? null : teacher.getEmail(),
                academicGroup.isActive()
        );
    }
}
