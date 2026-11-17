package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.TeacherRequestDTO;
import com.subrata.studentmanagement.dto.TeacherResponseDTO;
import com.subrata.studentmanagement.entity.Department;
import com.subrata.studentmanagement.entity.Teacher;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.DepartmentNotFoundException;
import com.subrata.studentmanagement.exception.TeacherEmailAlreadyExistsException;
import com.subrata.studentmanagement.exception.TeacherNotFoundException;
import com.subrata.studentmanagement.repository.AcademicGroupRepository;
import com.subrata.studentmanagement.repository.AcademicGroupSubjectRepository;
import com.subrata.studentmanagement.repository.DepartmentRepository;
import com.subrata.studentmanagement.repository.TeacherRepository;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Locale;
@Service
@Transactional
public class TeacherServiceImpl implements TeacherService {
    private final TeacherRepository teacherRepository;
    private final UserAccountRepository userAccountRepository;
    private final DepartmentRepository departmentRepository;
    private final AcademicGroupRepository academicGroupRepository;
    private final AcademicGroupSubjectRepository academicGroupSubjectRepository;
    public TeacherServiceImpl(
            TeacherRepository teacherRepository,
            UserAccountRepository userAccountRepository,
            DepartmentRepository departmentRepository,
            AcademicGroupRepository academicGroupRepository,
            AcademicGroupSubjectRepository academicGroupSubjectRepository
    ) {
        this.teacherRepository = teacherRepository;
        this.userAccountRepository = userAccountRepository;
        this.departmentRepository = departmentRepository;
        this.academicGroupRepository = academicGroupRepository;
        this.academicGroupSubjectRepository = academicGroupSubjectRepository;
    }
    @Override
    public TeacherResponseDTO createTeacher(TeacherRequestDTO request) {
        String normalizedEmail = normalizeEmail(request.email());
        if (teacherRepository.existsByEmail(normalizedEmail)) {
            throw new TeacherEmailAlreadyExistsException(
                    "Teacher email already exists"
            );
        }
        Teacher teacher = new Teacher();
        updateTeacherFields(teacher, request);
        Teacher savedTeacher = teacherRepository.save(teacher);
        return convertToResponseDTO(savedTeacher);
    }
    @Override
    @Transactional(readOnly = true)
    public Page<TeacherResponseDTO> getAllTeachers(
            int page,
            int size,
            String sortBy,
            String direction
    ) {
        validatePagination(page, size);
        validateSort(sortBy, direction);
        Pageable pageable = createPageable(
                page,
                size,
                sortBy,
                direction
        );
        return teacherRepository.findAll(pageable)
                .map(this::convertToResponseDTO);
    }
    @Override
    @Transactional(readOnly = true)
    public TeacherResponseDTO getTeacherById(Long id) {
        return convertToResponseDTO(findTeacherById(id));
    }
    @Override
    public TeacherResponseDTO updateTeacher(
            Long id,
            TeacherRequestDTO request
    ) {
        Teacher teacher = findTeacherByIdForUpdate(id);
        String normalizedEmail = normalizeEmail(request.email());
        teacherRepository.findByEmail(normalizedEmail)
                .ifPresent(existingTeacher -> {
                    if (!existingTeacher.getId().equals(id)) {
                        throw new TeacherEmailAlreadyExistsException(
                                "Teacher email already exists"
                        );
                    }
                });
        updateTeacherFields(teacher, request);
        Teacher updatedTeacher = teacherRepository.save(teacher);
        return convertToResponseDTO(updatedTeacher);
    }
    @Override
    public TeacherResponseDTO updateTeacherStatus(
            Long id,
            boolean active
    ) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Teacher ID must be greater than 0"
            );
        }
        Teacher teacher = teacherRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new TeacherNotFoundException(
                        "Teacher with ID " + id + " not found"
                ));
        if (!active) {
            if (academicGroupRepository
                    .existsByClassTeacherIdAndActiveTrue(id)) {
                throw new IllegalArgumentException(
                        "The teacher cannot be deactivated while assigned "
                                + "as class teacher to an active academic group."
                );
            }
            if (academicGroupSubjectRepository
                    .existsByTeacher_IdAndActiveTrue(id)) {
                throw new IllegalArgumentException(
                        "The teacher cannot be deactivated while active "
                                + "subject offerings are assigned."
                );
            }
        }
        teacher.setActive(active);
        Teacher updatedTeacher = teacherRepository.save(teacher);
        // Deactivating a teacher disables the linked login account.
        // Reactivation does not automatically enable that account.
        if (!active) {
            userAccountRepository.findByTeacher_Id(id)
                    .ifPresent(account -> {
                        account.setEnabled(false);
                        userAccountRepository.save(account);
                    });
        }
        return convertToResponseDTO(updatedTeacher);
    }
    private Teacher findTeacherByIdForUpdate(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Teacher ID must be greater than 0"
            );
        }
        return teacherRepository.findByIdForUpdate(id)
                .orElseThrow(() ->
                        new TeacherNotFoundException(
                                "Teacher with ID " + id + " not found"
                        )
                );
    }
    private Teacher findTeacherById(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Teacher ID must be greater than 0"
            );
        }
        return teacherRepository.findById(id)
                .orElseThrow(() ->
                        new TeacherNotFoundException(
                                "Teacher with ID " + id + " not found"
                        )
                );
    }
    private Department findActiveDepartment(String departmentCode) {
        if (departmentCode == null || departmentCode.isBlank()) {
            throw new IllegalArgumentException(
                    "Teacher department is required"
            );
        }
        String normalizedCode = departmentCode.trim();
        Department department = departmentRepository
                .findByDepartmentCodeIgnoreCase(normalizedCode)
                .orElseThrow(() ->
                        new DepartmentNotFoundException(
                                "Department not found: " + normalizedCode
                        )
                );
        if (!department.isActive()) {
            throw new IllegalArgumentException(
                    "Cannot assign a teacher to an inactive department"
            );
        }
        return department;
    }
    private void validateDepartmentChange(
            Teacher teacher,
            Department newDepartment
    ) {
        Department currentDepartment = teacher.getDepartmentRecord();
        // No existing relationship, or no actual department change.
        if (currentDepartment == null
                || currentDepartment.getId().equals(newDepartment.getId())) {
            return;
        }
        Long teacherId = teacher.getId();
        if (teacherId == null) {
            return;
        }
        academicGroupRepository.findByClassTeacherId(teacherId)
                .ifPresent(group -> {
                    if (!group.getDepartment().getId()
                            .equals(newDepartment.getId())) {
                        throw new IllegalArgumentException(
                                "Cannot change teacher department while the teacher is assigned as a class teacher to another department"
                        );
                    }
                });
        boolean hasConflictingSubjectOffering =
                academicGroupSubjectRepository
                        .findByTeacher_IdAndActiveTrueOrderByAcademicGroup_IdAsc(
                                teacherId
                        )
                        .stream()
                        .anyMatch(offering ->
                                !offering.getAcademicGroup()
                                        .getDepartment()
                                        .getId()
                                        .equals(newDepartment.getId())
                        );
        if (hasConflictingSubjectOffering) {
            throw new IllegalArgumentException(
                    "Cannot change teacher department while the teacher has active subject offerings in another department"
            );
        }
    }    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
    private String normalizePhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        return phone.trim();
    }
    private void updateTeacherFields(
            Teacher teacher,
            TeacherRequestDTO request
    ) {
        Department department = findActiveDepartment(request.department());
        validateDepartmentChange(teacher, department);
        teacher.setName(request.name().trim());
        teacher.setEmail(normalizeEmail(request.email()));
        teacher.setPhone(normalizePhone(request.phone()));
        teacher.setSubject(request.subject().trim());
        teacher.setQualification(
                request.qualification() == null
                        ? null
                        : request.qualification().trim()
        );
        teacher.setJoiningDate(request.joiningDate());
        // Preserve the existing API field while maintaining the FK relation.
        teacher.setDepartment(department.getDepartmentCode());
        teacher.setDepartmentRecord(department);
    }
    private void validatePagination(int page, int size) {
        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative"
            );
        }
        if (size <= 0) {
            throw new IllegalArgumentException(
                    "Page size must be greater than 0"
            );
        }
        if (size > 100) {
            throw new IllegalArgumentException(
                    "Page size cannot be greater than 100"
            );
        }
    }
    private void validateSort(String sortBy, String direction) {
        List<String> allowedSortFields = List.of(
                "id",
                "name",
                "email",
                "department",
                "subject",
                "joiningDate"
        );
        if (sortBy == null || !allowedSortFields.contains(sortBy)) {
            throw new IllegalArgumentException(
                    "Invalid teacher sort field: " + sortBy
            );
        }
        if (direction == null ||
                (!direction.equalsIgnoreCase("asc")
                        && !direction.equalsIgnoreCase("desc"))) {
            throw new IllegalArgumentException(
                    "Sort direction must be either 'asc' or 'desc'"
            );
        }
    }
    private Pageable createPageable(
            int page,
            int size,
            String sortBy,
            String direction
    ) {
        Sort sort = direction.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();
        return PageRequest.of(page, size, sort);
    }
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