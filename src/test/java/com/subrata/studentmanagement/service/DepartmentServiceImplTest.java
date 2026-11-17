package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.DepartmentRequestDTO;
import com.subrata.studentmanagement.dto.DepartmentResponseDTO;
import com.subrata.studentmanagement.entity.Department;
import com.subrata.studentmanagement.exception.DepartmentAlreadyExistsException;
import com.subrata.studentmanagement.exception.DepartmentNotFoundException;
import com.subrata.studentmanagement.repository.DepartmentRepository;
import com.subrata.studentmanagement.service.impl.DepartmentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class DepartmentServiceImplTest {
    @Mock
    private DepartmentRepository departmentRepository;
    @InjectMocks
    private DepartmentServiceImpl departmentService;
    private Department department;
    private DepartmentRequestDTO requestDTO;
    @BeforeEach
    void setUp() {
        department = new Department();
        department.setId(1L);
        department.setDepartmentCode("ECE");
        department.setDepartmentName("Electronics and Communication Engineering");
        department.setActive(true);
        requestDTO = new DepartmentRequestDTO(
                "ECE",
                "Electronics and Communication Engineering"
        );
    }
    // ============================================================
    // CREATE DEPARTMENT
    // ============================================================
    @Test
    void createDepartment_shouldCreateDepartmentSuccessfully() {
        when(departmentRepository.findByDepartmentCodeIgnoreCase("ECE"))
                .thenReturn(Optional.empty());
        when(departmentRepository.saveAndFlush(any(Department.class)))
                .thenReturn(department);
        DepartmentResponseDTO response =
                departmentService.createDepartment(requestDTO);
        assertNotNull(response);
        assertEquals(1L, response.id());
        assertEquals("ECE", response.departmentCode());
        assertEquals(
                "Electronics and Communication Engineering",
                response.departmentName()
        );
        assertTrue(response.active());
        verify(departmentRepository)
                .findByDepartmentCodeIgnoreCase("ECE");
        verify(departmentRepository).saveAndFlush(any(Department.class));
    }
    // ============================================================
    // NORMALIZE DEPARTMENT CODE
    // ============================================================
    @Test
    void createDepartment_shouldTrimAndUppercaseDepartmentCode() {
        DepartmentRequestDTO input = new DepartmentRequestDTO(
                "  ece  ",
                " Electronics and Communication Engineering "
        );
        when(departmentRepository.findByDepartmentCodeIgnoreCase("ECE"))
                .thenReturn(Optional.empty());
        when(departmentRepository.saveAndFlush(any(Department.class)))
                .thenAnswer(invocation -> {
                    Department saved = invocation.getArgument(0);
                    saved.setId(1L);
                    return saved;
                });
        DepartmentResponseDTO response =
                departmentService.createDepartment(input);
        assertEquals("ECE", response.departmentCode());
        assertEquals(
                "Electronics and Communication Engineering",
                response.departmentName()
        );
        verify(departmentRepository).saveAndFlush(any(Department.class));
    }
    // ============================================================
    // DUPLICATE DEPARTMENT CODE
    // ============================================================
    @Test
    void createDepartment_shouldRejectDuplicateDepartmentCode() {
        when(departmentRepository.findByDepartmentCodeIgnoreCase("ECE"))
                .thenReturn(Optional.of(department));
        assertThrows(
                DepartmentAlreadyExistsException.class,
                () -> departmentService.createDepartment(requestDTO)
        );
        verify(departmentRepository, never()).saveAndFlush(any(Department.class));
    }
    @Test
    void createDepartment_shouldTranslateConcurrentDuplicateCodeViolation() {
        when(departmentRepository.findByDepartmentCodeIgnoreCase("ECE"))
                .thenReturn(Optional.empty());
        ConstraintViolationException constraintViolation =
                new ConstraintViolationException(
                        "Duplicate department code",
                        null,
                        "uk_department_code"
                );
        when(departmentRepository.saveAndFlush(any(Department.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "Database constraint violation",
                        constraintViolation
                ));
        assertThrows(
                DepartmentAlreadyExistsException.class,
                () -> departmentService.createDepartment(requestDTO)
        );
    }
    @Test
    void updateDepartment_shouldTranslateConcurrentDuplicateCodeViolation() {
        DepartmentRequestDTO updateRequest =
                new DepartmentRequestDTO("CSE", "Computer Science");
        when(departmentRepository.findById(1L))
                .thenReturn(Optional.of(department));
        when(departmentRepository.findByDepartmentCodeIgnoreCase("CSE"))
                .thenReturn(Optional.empty());
        ConstraintViolationException constraintViolation =
                new ConstraintViolationException(
                        "Duplicate department code",
                        null,
                        "uk_department_code"
                );
        when(departmentRepository.saveAndFlush(any(Department.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "Database constraint violation",
                        constraintViolation
                ));
        assertThrows(
                DepartmentAlreadyExistsException.class,
                () -> departmentService.updateDepartment(1L, updateRequest)
        );
    }
    @Test
    void createDepartment_shouldPropagateUnrelatedIntegrityViolation() {
        when(departmentRepository.findByDepartmentCodeIgnoreCase("ECE"))
                .thenReturn(Optional.empty());
        ConstraintViolationException constraintViolation =
                new ConstraintViolationException(
                        "Different database constraint",
                        null,
                        "uk_another_constraint"
                );
        when(departmentRepository.saveAndFlush(any(Department.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "Database constraint violation",
                        constraintViolation
                ));
        assertThrows(
                DataIntegrityViolationException.class,
                () -> departmentService.createDepartment(requestDTO)
        );
    }    // ============================================================
    // INVALID DEPARTMENT CODE
    // ============================================================
    @Test
    void createDepartment_shouldRejectBlankDepartmentCode() {
        DepartmentRequestDTO invalidRequest =
                new DepartmentRequestDTO("   ", "Department");
        assertThrows(
                IllegalArgumentException.class,
                () -> departmentService.createDepartment(invalidRequest)
        );
        verifyNoInteractions(departmentRepository);
    }
    // ============================================================
    // GET DEPARTMENT BY ID
    // ============================================================
    @Test
    void getDepartmentById_shouldReturnDepartment() {
        when(departmentRepository.findById(1L))
                .thenReturn(Optional.of(department));
        DepartmentResponseDTO response =
                departmentService.getDepartmentById(1L);
        assertNotNull(response);
        assertEquals(1L, response.id());
        assertEquals("ECE", response.departmentCode());
        verify(departmentRepository).findById(1L);
    }
    // ============================================================
    // DEPARTMENT NOT FOUND
    // ============================================================
    @Test
    void getDepartmentById_shouldThrowExceptionWhenNotFound() {
        when(departmentRepository.findById(999L))
                .thenReturn(Optional.empty());
        assertThrows(
                DepartmentNotFoundException.class,
                () -> departmentService.getDepartmentById(999L)
        );
        verify(departmentRepository).findById(999L);
    }
    // ============================================================
    // INVALID DEPARTMENT ID
    // ============================================================
    @Test
    void getDepartmentById_shouldRejectInvalidId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> departmentService.getDepartmentById(0L)
        );
        verifyNoInteractions(departmentRepository);
    }
    // ============================================================
    // UPDATE DEPARTMENT
    // ============================================================
    @Test
    void updateDepartment_shouldUpdateSuccessfully() {
        DepartmentRequestDTO updateRequest =
                new DepartmentRequestDTO(
                        "CSE",
                        "Computer Science and Engineering"
                );
        when(departmentRepository.findById(1L))
                .thenReturn(Optional.of(department));
        when(departmentRepository.findByDepartmentCodeIgnoreCase("CSE"))
                .thenReturn(Optional.empty());
        when(departmentRepository.saveAndFlush(any(Department.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        DepartmentResponseDTO response =
                departmentService.updateDepartment(1L, updateRequest);
        assertEquals("CSE", response.departmentCode());
        assertEquals(
                "Computer Science and Engineering",
                response.departmentName()
        );
        verify(departmentRepository).saveAndFlush(department);
    }
    // ============================================================
    // UPDATE WITH EXISTING DEPARTMENT CODE
    // ============================================================
    @Test
    void updateDepartment_shouldRejectAnotherDepartmentsCode() {
        Department anotherDepartment = new Department();
        anotherDepartment.setId(2L);
        anotherDepartment.setDepartmentCode("CSE");
        anotherDepartment.setActive(true);
        DepartmentRequestDTO updateRequest =
                new DepartmentRequestDTO("CSE", "Computer Science");
        when(departmentRepository.findById(1L))
                .thenReturn(Optional.of(department));
        when(departmentRepository.findByDepartmentCodeIgnoreCase("CSE"))
                .thenReturn(Optional.of(anotherDepartment));
        assertThrows(
                DepartmentAlreadyExistsException.class,
                () -> departmentService.updateDepartment(1L, updateRequest)
        );
        verify(departmentRepository, never()).saveAndFlush(any(Department.class));
    }
    // ============================================================
    // UPDATE WITHOUT CHANGING DEPARTMENT CODE
    // ============================================================
    @Test
    void updateDepartment_shouldAllowKeepingItsOwnCode() {
        when(departmentRepository.findById(1L))
                .thenReturn(Optional.of(department));
        when(departmentRepository.findByDepartmentCodeIgnoreCase("ECE"))
                .thenReturn(Optional.of(department));
        when(departmentRepository.saveAndFlush(any(Department.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        DepartmentResponseDTO response =
                departmentService.updateDepartment(1L, requestDTO);
        assertEquals("ECE", response.departmentCode());
        verify(departmentRepository).saveAndFlush(department);
    }
    // ============================================================
    // ACTIVATE / DEACTIVATE DEPARTMENT
    // ============================================================
    @Test
    void updateDepartmentStatus_shouldDeactivateDepartment() {
        when(departmentRepository.findById(1L))
                .thenReturn(Optional.of(department));
        when(departmentRepository.save(any(Department.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        DepartmentResponseDTO response =
                departmentService.updateDepartmentStatus(1L, false);
        assertFalse(response.active());
        verify(departmentRepository).save(department);
    }
    @Test
    void updateDepartmentStatus_shouldActivateDepartment() {
        department.setActive(false);
        when(departmentRepository.findById(1L))
                .thenReturn(Optional.of(department));
        when(departmentRepository.save(any(Department.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        DepartmentResponseDTO response =
                departmentService.updateDepartmentStatus(1L, true);
        assertTrue(response.active());
        verify(departmentRepository).save(department);
    }
    // ============================================================
    // GET ACTIVE DEPARTMENTS
    // ============================================================
    @Test
    void getActiveDepartments_shouldReturnOnlyActiveDepartments() {
        when(departmentRepository.findByActiveTrue())
                .thenReturn(List.of(department));
        List<DepartmentResponseDTO> response =
                departmentService.getActiveDepartments();
        assertEquals(1, response.size());
        assertEquals("ECE", response.get(0).departmentCode());
        assertTrue(response.get(0).active());
        verify(departmentRepository).findByActiveTrue();
    }
    // ============================================================
    // PAGINATION
    // ============================================================
    @Test
    void getAllDepartments_shouldReturnPaginatedDepartments() {
        Page<Department> departmentPage =
                new PageImpl<>(
                        List.of(department),
                        PageRequest.of(0, 5),
                        1
                );
        when(departmentRepository.findAll(any(Pageable.class)))
                .thenReturn(departmentPage);
        Page<DepartmentResponseDTO> response =
                departmentService.getAllDepartments(
                        0,
                        5,
                        "id",
                        "asc"
                );
        assertEquals(1, response.getContent().size());
        assertEquals(0, response.getNumber());
        assertEquals(5, response.getSize());
        assertEquals(1, response.getTotalElements());
        verify(departmentRepository).findAll(any(Pageable.class));
    }
    // ============================================================
    // INVALID PAGE
    // ============================================================
    @Test
    void getAllDepartments_shouldRejectNegativePage() {
        assertThrows(
                IllegalArgumentException.class,
                () -> departmentService.getAllDepartments(
                        -1,
                        5,
                        "id",
                        "asc"
                )
        );
        verifyNoInteractions(departmentRepository);
    }
    // ============================================================
    // INVALID PAGE SIZE
    // ============================================================
    @Test
    void getAllDepartments_shouldRejectInvalidPageSize() {
        assertThrows(
                IllegalArgumentException.class,
                () -> departmentService.getAllDepartments(
                        0,
                        0,
                        "id",
                        "asc"
                )
        );
        verifyNoInteractions(departmentRepository);
    }
    @Test
    void getAllDepartments_shouldRejectPageSizeGreaterThan100() {
        assertThrows(
                IllegalArgumentException.class,
                () -> departmentService.getAllDepartments(
                        0,
                        101,
                        "id",
                        "asc"
                )
        );
        verifyNoInteractions(departmentRepository);
    }
    // ============================================================
    // INVALID SORT FIELD
    // ============================================================
    @Test
    void getAllDepartments_shouldRejectInvalidSortField() {
        assertThrows(
                IllegalArgumentException.class,
                () -> departmentService.getAllDepartments(
                        0,
                        5,
                        "invalid",
                        "asc"
                )
        );
        verifyNoInteractions(departmentRepository);
    }
    // ============================================================
    // INVALID SORT DIRECTION
    // ============================================================
    @Test
    void getAllDepartments_shouldRejectInvalidSortDirection() {
        assertThrows(
                IllegalArgumentException.class,
                () -> departmentService.getAllDepartments(
                        0,
                        5,
                        "id",
                        "random"
                )
        );
        verifyNoInteractions(departmentRepository);
    }
}