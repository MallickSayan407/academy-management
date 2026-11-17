package com.subrata.studentmanagement.service.impl;
import com.subrata.studentmanagement.dto.DepartmentRequestDTO;
import com.subrata.studentmanagement.dto.DepartmentResponseDTO;
import com.subrata.studentmanagement.entity.Department;
import com.subrata.studentmanagement.exception.DepartmentAlreadyExistsException;
import com.subrata.studentmanagement.exception.DepartmentNotFoundException;
import com.subrata.studentmanagement.repository.DepartmentRepository;
import com.subrata.studentmanagement.service.DepartmentService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.dao.DataIntegrityViolationException;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Locale;
import java.util.Set;
@Service
@Transactional(readOnly = true)
public class DepartmentServiceImpl implements DepartmentService {
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id",
            "departmentCode",
            "departmentName",
            "active"
    );
    private final DepartmentRepository departmentRepository;
    public DepartmentServiceImpl(
            DepartmentRepository departmentRepository
    ) {
        this.departmentRepository = departmentRepository;
    }
    @Override
    @Transactional
    public DepartmentResponseDTO createDepartment(
            DepartmentRequestDTO request
    ) {
        String departmentCode = normalizeDepartmentCode(
                request.departmentCode()
        );
        ensureDepartmentCodeAvailable(departmentCode, null);
        Department department = new Department();
        department.setDepartmentCode(departmentCode);
        department.setDepartmentName(
                normalizeDepartmentName(request.departmentName())
        );
        department.setActive(true);
        Department savedDepartment;
        try {
            savedDepartment = departmentRepository.saveAndFlush(department);
        } catch (DataIntegrityViolationException ex) {
            if (isDepartmentCodeConstraintViolation(ex)) {
                throw new DepartmentAlreadyExistsException(
                        "Department code already exists: " + departmentCode
                );
            }
            throw ex;
        }
        return toResponseDTO(savedDepartment);
    }
    @Override
    public Page<DepartmentResponseDTO> getAllDepartments(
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
        if (sortBy == null
                || !ALLOWED_SORT_FIELDS.contains(sortBy)) {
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
        Sort.Direction sortDirection =
                Sort.Direction.fromString(direction);
        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(sortDirection, sortBy)
        );
        return departmentRepository.findAll(pageable)
                .map(this::toResponseDTO);
    }
    @Override
    public DepartmentResponseDTO getDepartmentById(Long id) {
        return toResponseDTO(findDepartmentById(id));
    }
    @Override
    @Transactional
    public DepartmentResponseDTO updateDepartment(
            Long id,
            DepartmentRequestDTO request
    ) {
        Department department = findDepartmentById(id);
        String departmentCode = normalizeDepartmentCode(
                request.departmentCode()
        );
        ensureDepartmentCodeAvailable(departmentCode, id);
        department.setDepartmentCode(departmentCode);
        department.setDepartmentName(
                normalizeDepartmentName(request.departmentName())
        );
        Department updatedDepartment;
        try {
            updatedDepartment = departmentRepository.saveAndFlush(department);
        } catch (DataIntegrityViolationException ex) {
            if (isDepartmentCodeConstraintViolation(ex)) {
                throw new DepartmentAlreadyExistsException(
                        "Department code already exists: " + departmentCode
                );
            }
            throw ex;
        }
        return toResponseDTO(updatedDepartment);
    }
    @Override
    @Transactional
    public DepartmentResponseDTO updateDepartmentStatus(
            Long id,
            boolean active
    ) {
        Department department = findDepartmentById(id);
        department.setActive(active);
        Department updatedDepartment =
                departmentRepository.save(department);
        return toResponseDTO(updatedDepartment);
    }
    @Override
    public List<DepartmentResponseDTO> getActiveDepartments() {
        return departmentRepository.findByActiveTrue()
                .stream()
                .map(this::toResponseDTO)
                .toList();
    }
    private boolean isDepartmentCodeConstraintViolation(Throwable exception) {
        Throwable current = exception;
        while (current != null) {
            if (current instanceof ConstraintViolationException violation) {
                String constraintName = violation.getConstraintName();
                return constraintName != null
                        && constraintName.equalsIgnoreCase("uk_department_code");
            }
            current = current.getCause();
        }
        return false;
    }
    private Department findDepartmentById(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Department ID must be a positive number."
            );
        }
        return departmentRepository.findById(id)
                .orElseThrow(() ->
                        new DepartmentNotFoundException(
                                "Department not found with ID: " + id
                        )
                );
    }
    private void ensureDepartmentCodeAvailable(
            String departmentCode,
            Long currentDepartmentId
    ) {
        departmentRepository
                .findByDepartmentCodeIgnoreCase(departmentCode)
                .ifPresent(existingDepartment -> {
                    if (currentDepartmentId == null
                            || !existingDepartment.getId()
                            .equals(currentDepartmentId)) {
                        throw new DepartmentAlreadyExistsException(
                                "Department code already exists: "
                                        + departmentCode
                        );
                    }
                });
    }
    private String normalizeDepartmentCode(String departmentCode) {
        if (departmentCode == null
                || departmentCode.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Department code cannot be empty."
            );
        }
        String normalizedCode = departmentCode
                .trim()
                .toUpperCase(Locale.ROOT);
        if (normalizedCode.length() > 255) {
            throw new IllegalArgumentException(
                    "Department code cannot exceed 255 characters."
            );
        }
        return normalizedCode;
    }
    private String normalizeDepartmentName(String departmentName) {
        if (departmentName == null
                || departmentName.trim().isEmpty()) {
            return null;
        }
        String normalizedName = departmentName.trim();
        if (normalizedName.length() > 150) {
            throw new IllegalArgumentException(
                    "Department name cannot exceed 150 characters."
            );
        }
        return normalizedName;
    }
    private DepartmentResponseDTO toResponseDTO(
            Department department
    ) {
        return new DepartmentResponseDTO(
                department.getId(),
                department.getDepartmentCode(),
                department.getDepartmentName(),
                department.isActive()
        );
    }
}