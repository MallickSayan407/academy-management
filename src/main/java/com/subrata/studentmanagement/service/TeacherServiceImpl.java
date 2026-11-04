package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.TeacherRequestDTO;
import com.subrata.studentmanagement.dto.TeacherResponseDTO;
import com.subrata.studentmanagement.entity.Teacher;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.TeacherEmailAlreadyExistsException;
import com.subrata.studentmanagement.exception.TeacherNotFoundException;
import com.subrata.studentmanagement.repository.TeacherRepository;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
@Service
@Transactional
public class TeacherServiceImpl implements TeacherService {
    private final TeacherRepository teacherRepository;
    private final UserAccountRepository userAccountRepository;
    public TeacherServiceImpl(
            TeacherRepository teacherRepository,
            UserAccountRepository userAccountRepository
    ) {
        this.teacherRepository = teacherRepository;
        this.userAccountRepository = userAccountRepository;
    }
    // ============================================================
    // CREATE TEACHER
    // ============================================================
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
    // ============================================================
    // GET ALL TEACHERS - PAGINATION + SORTING
    // ============================================================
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
    // ============================================================
    // GET TEACHER BY ID
    // ============================================================
    @Override
    @Transactional(readOnly = true)
    public TeacherResponseDTO getTeacherById(Long id) {
        Teacher teacher = findTeacherById(id);
        return convertToResponseDTO(teacher);
    }
    // ============================================================
    // UPDATE TEACHER
    // ============================================================
    @Override
    public TeacherResponseDTO updateTeacher(
            Long id,
            TeacherRequestDTO request
    ) {
        Teacher teacher = findTeacherById(id);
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
    // ============================================================
    // ACTIVATE / DEACTIVATE TEACHER
    // ============================================================
    @Override
    public TeacherResponseDTO updateTeacherStatus(
            Long id,
            boolean active
    ) {
        Teacher teacher = findTeacherById(id);
        teacher.setActive(active);
        Teacher updatedTeacher = teacherRepository.save(teacher);
        // --------------------------------------------------------
        // SECURITY RULE:
        // Deactivating a Teacher disables the linked login account.
        // Reactivating a Teacher does NOT automatically enable it.
        // --------------------------------------------------------
        if (!active) {
            userAccountRepository.findByTeacher_Id(id)
                    .ifPresent(account -> {
                        account.setEnabled(false);
                        userAccountRepository.save(account);
                    });
        }
        return convertToResponseDTO(updatedTeacher);
    }
    // ============================================================
    // FIND TEACHER BY ID
    // ============================================================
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
    // ============================================================
    // EMAIL NORMALIZATION
    // ============================================================
    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(java.util.Locale.ROOT);
    }
    private String normalizePhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        return phone.trim();
    }
    // ============================================================
    // UPDATE ENTITY FIELDS
    // ============================================================
    private void updateTeacherFields(
            Teacher teacher,
            TeacherRequestDTO request
    ) {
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
        teacher.setDepartment(request.department().trim());
    }
    // ============================================================
    // PAGINATION VALIDATION
    // ============================================================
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
    // ============================================================
    // SORT VALIDATION
    // ============================================================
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
    // ============================================================
    // CREATE PAGEABLE
    // ============================================================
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