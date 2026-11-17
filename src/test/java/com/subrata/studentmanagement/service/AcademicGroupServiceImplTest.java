package com.subrata.studentmanagement.service;

import org.springframework.test.util.ReflectionTestUtils;
import com.subrata.studentmanagement.dto.AcademicGroupRequestDTO;
import com.subrata.studentmanagement.dto.AcademicGroupResponseDTO;
import com.subrata.studentmanagement.entity.AcademicGroup;
import com.subrata.studentmanagement.entity.Department;
import com.subrata.studentmanagement.entity.Semester;
import com.subrata.studentmanagement.entity.Teacher;
import com.subrata.studentmanagement.exception.AcademicGroupAlreadyExistsException;
import com.subrata.studentmanagement.exception.AcademicGroupInUseException;
import com.subrata.studentmanagement.exception.AcademicGroupNotFoundException;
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
import com.subrata.studentmanagement.service.impl.AcademicGroupServiceImpl;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class AcademicGroupServiceImplTest {
    @Mock
    private AcademicGroupRepository academicGroupRepository;
    @Mock
    private DepartmentRepository departmentRepository;
    @Mock
    private SemesterRepository semesterRepository;
    @Mock
    private TeacherRepository teacherRepository;
    @Mock
    private StudentEnrollmentRepository studentEnrollmentRepository;
    @Mock
    private AcademicGroupSubjectRepository academicGroupSubjectRepository;
    @Mock
    private AssignmentRepository assignmentRepository;
    @InjectMocks
    private AcademicGroupServiceImpl academicGroupService;
    private Department department;
    private Semester semester;
    private Teacher teacher;
    private AcademicGroup academicGroup;
    private AcademicGroupRequestDTO requestDTO;
    @BeforeEach
    void setUp() {
        department = new Department();
        ReflectionTestUtils.setField(department, "id", 1L);
        department.setDepartmentCode("CSE");
        department.setDepartmentName("Computer Science and Engineering");
        department.setActive(true);
        semester = new Semester();
        ReflectionTestUtils.setField(semester, "id", 1L);
        semester.setSemesterNumber(1);
        semester.setSemesterName("Semester 1");
        semester.setStartDate(LocalDate.of(2026, 7, 1));
        semester.setEndDate(LocalDate.of(2026, 12, 31));
        semester.setActive(true);
        teacher = new Teacher();
        ReflectionTestUtils.setField(teacher, "id", 4L);
        teacher.setName("Rahul Kumar");
        teacher.setEmail("rahul@example.com");
        teacher.setSubject("Mathematics");
        teacher.setDepartment("Science");
        teacher.setActive(true);
        academicGroup = new AcademicGroup();
        academicGroup.setDepartment(department);
        academicGroup.setSemester(semester);
        academicGroup.setClassTeacher(null);
        academicGroup.setActive(true);
        requestDTO = new AcademicGroupRequestDTO(1L, 1L);
    }
    // ============================================================
    // CREATE ACADEMIC GROUP
    // ============================================================
    @Test
    void createAcademicGroup_shouldCreateSuccessfully() {
        when(departmentRepository.findById(1L))
                .thenReturn(Optional.of(department));
        when(semesterRepository.findById(1L))
                .thenReturn(Optional.of(semester));
        when(academicGroupRepository.findByDepartmentIdAndSemesterId(1L, 1L))
                .thenReturn(Optional.empty());
        when(academicGroupRepository.saveAndFlush(any(AcademicGroup.class)))
                .thenAnswer(invocation -> {
                    AcademicGroup saved = invocation.getArgument(0);
                    ReflectionTestUtils.setField(saved, "id", 10L);
                    return saved;
                });
        AcademicGroupResponseDTO response =
                academicGroupService.createAcademicGroup(requestDTO);
        assertNotNull(response);
        assertEquals(10L, response.id());
        assertEquals(1L, response.departmentId());
        assertEquals("CSE", response.departmentCode());
        assertEquals("Computer Science and Engineering", response.departmentName());
        assertEquals(1L, response.semesterId());
        assertEquals(1, response.semesterNumber());
        assertEquals("Semester 1", response.semesterName());
        assertNull(response.classTeacherId());
        assertTrue(response.active());
        verify(academicGroupRepository).saveAndFlush(any(AcademicGroup.class));
    }
    @Test
    void createAcademicGroup_shouldRejectNullRequest() {
        assertThrows(
                IllegalArgumentException.class,
                () -> academicGroupService.createAcademicGroup(null)
        );
        verifyNoInteractions(
                departmentRepository,
                semesterRepository,
                academicGroupRepository
        );
    }
    @Test
    void createAcademicGroup_shouldRejectInvalidDepartmentId() {
        AcademicGroupRequestDTO invalid =
                new AcademicGroupRequestDTO(0L, 1L);
        assertThrows(
                IllegalArgumentException.class,
                () -> academicGroupService.createAcademicGroup(invalid)
        );
        verifyNoInteractions(departmentRepository, semesterRepository);
    }
    @Test
    void createAcademicGroup_shouldRejectInvalidSemesterId() {
        AcademicGroupRequestDTO invalid =
                new AcademicGroupRequestDTO(1L, -1L);
        assertThrows(
                IllegalArgumentException.class,
                () -> academicGroupService.createAcademicGroup(invalid)
        );
        verifyNoInteractions(departmentRepository, semesterRepository);
    }
    @Test
    void createAcademicGroup_shouldRejectUnknownDepartment() {
        when(departmentRepository.findById(1L))
                .thenReturn(Optional.empty());
        assertThrows(
                DepartmentNotFoundException.class,
                () -> academicGroupService.createAcademicGroup(requestDTO)
        );
        verifyNoInteractions(semesterRepository);
        verify(academicGroupRepository, never())
                .saveAndFlush(any(AcademicGroup.class));
    }
    @Test
    void createAcademicGroup_shouldRejectUnknownSemester() {
        when(departmentRepository.findById(1L))
                .thenReturn(Optional.of(department));
        when(semesterRepository.findById(1L))
                .thenReturn(Optional.empty());
        assertThrows(
                SemesterNotFoundException.class,
                () -> academicGroupService.createAcademicGroup(requestDTO)
        );
        verify(academicGroupRepository, never())
                .saveAndFlush(any(AcademicGroup.class));
    }
    @Test
    void createAcademicGroup_shouldRejectInactiveDepartment() {
        department.setActive(false);
        when(departmentRepository.findById(1L))
                .thenReturn(Optional.of(department));
        when(semesterRepository.findById(1L))
                .thenReturn(Optional.of(semester));
        assertThrows(
                IllegalArgumentException.class,
                () -> academicGroupService.createAcademicGroup(requestDTO)
        );
        verify(academicGroupRepository, never())
                .saveAndFlush(any(AcademicGroup.class));
    }
    @Test
    void createAcademicGroup_shouldRejectInactiveSemester() {
        semester.setActive(false);
        when(departmentRepository.findById(1L))
                .thenReturn(Optional.of(department));
        when(semesterRepository.findById(1L))
                .thenReturn(Optional.of(semester));
        assertThrows(
                IllegalArgumentException.class,
                () -> academicGroupService.createAcademicGroup(requestDTO)
        );
        verify(academicGroupRepository, never())
                .saveAndFlush(any(AcademicGroup.class));
    }
    @Test
    void createAcademicGroup_shouldRejectDuplicateCombination() {
        AcademicGroup existing = new AcademicGroup();
        ReflectionTestUtils.setField(existing, "id", 20L);
        when(departmentRepository.findById(1L))
                .thenReturn(Optional.of(department));
        when(semesterRepository.findById(1L))
                .thenReturn(Optional.of(semester));
        when(academicGroupRepository.findByDepartmentIdAndSemesterId(1L, 1L))
                .thenReturn(Optional.of(existing));
        assertThrows(
                AcademicGroupAlreadyExistsException.class,
                () -> academicGroupService.createAcademicGroup(requestDTO)
        );
        verify(academicGroupRepository, never())
                .saveAndFlush(any(AcademicGroup.class));
    }
    @Test
    void createAcademicGroup_shouldTranslateConcurrentDuplicateViolation() {
        when(departmentRepository.findById(1L))
                .thenReturn(Optional.of(department));
        when(semesterRepository.findById(1L))
                .thenReturn(Optional.of(semester));
        when(academicGroupRepository.findByDepartmentIdAndSemesterId(1L, 1L))
                .thenReturn(Optional.empty());
        ConstraintViolationException violation =
                new ConstraintViolationException(
                        "Duplicate academic group",
                        null,
                        "uk_academic_group_department_semester"
                );
        when(academicGroupRepository.saveAndFlush(any(AcademicGroup.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "Database constraint violation",
                        violation
                ));
        assertThrows(
                AcademicGroupAlreadyExistsException.class,
                () -> academicGroupService.createAcademicGroup(requestDTO)
        );
    }
    @Test
    void createAcademicGroup_shouldPropagateUnrelatedIntegrityViolation() {
        when(departmentRepository.findById(1L))
                .thenReturn(Optional.of(department));
        when(semesterRepository.findById(1L))
                .thenReturn(Optional.of(semester));
        when(academicGroupRepository.findByDepartmentIdAndSemesterId(1L, 1L))
                .thenReturn(Optional.empty());
        ConstraintViolationException violation =
                new ConstraintViolationException(
                        "Different constraint",
                        null,
                        "another_constraint"
                );
        when(academicGroupRepository.saveAndFlush(any(AcademicGroup.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "Database constraint violation",
                        violation
                ));
        assertThrows(
                DataIntegrityViolationException.class,
                () -> academicGroupService.createAcademicGroup(requestDTO)
        );
    }
    // ============================================================
    // GET ACADEMIC GROUPS
    // ============================================================
    @Test
    void getAllAcademicGroups_shouldReturnPaginatedGroups() {
        ReflectionTestUtils.setField(academicGroup, "id", 10L);
        Page<AcademicGroup> groupPage = new PageImpl<>(
                List.of(academicGroup),
                PageRequest.of(0, 5),
                1
        );
        when(academicGroupRepository.findAll(any(PageRequest.class)))
                .thenReturn(groupPage);
        Page<AcademicGroupResponseDTO> response =
                academicGroupService.getAllAcademicGroups(
                        0, 5, "id", "asc"
                );
        assertEquals(1, response.getTotalElements());
        assertEquals(1, response.getTotalPages());
        assertEquals(10L, response.getContent().get(0).id());
        assertEquals("CSE", response.getContent().get(0).departmentCode());
    }
    @Test
    void getAllAcademicGroups_shouldRejectNegativePage() {
        assertThrows(
                IllegalArgumentException.class,
                () -> academicGroupService.getAllAcademicGroups(
                        -1, 5, "id", "asc"
                )
        );
        verifyNoInteractions(academicGroupRepository);
    }
    @Test
    void getAllAcademicGroups_shouldRejectInvalidPageSize() {
        assertThrows(
                IllegalArgumentException.class,
                () -> academicGroupService.getAllAcademicGroups(
                        0, 101, "id", "asc"
                )
        );
    }
    @Test
    void getAllAcademicGroups_shouldRejectZeroPageSize() {
        assertThrows(
                IllegalArgumentException.class,
                () -> academicGroupService.getAllAcademicGroups(
                        0, 0, "id", "asc"
                )
        );
    }
    @Test
    void getAllAcademicGroups_shouldRejectInvalidSortField() {
        assertThrows(
                IllegalArgumentException.class,
                () -> academicGroupService.getAllAcademicGroups(
                        0, 5, "department.name", "asc"
                )
        );
    }
    @Test
    void getAllAcademicGroups_shouldRejectInvalidSortDirection() {
        assertThrows(
                IllegalArgumentException.class,
                () -> academicGroupService.getAllAcademicGroups(
                        0, 5, "id", "sideways"
                )
        );
    }
    @Test
    void getAcademicGroupById_shouldReturnGroup() {
        ReflectionTestUtils.setField(academicGroup, "id", 10L);
        when(academicGroupRepository.findById(10L))
                .thenReturn(Optional.of(academicGroup));
        AcademicGroupResponseDTO response =
                academicGroupService.getAcademicGroupById(10L);
        assertEquals(10L, response.id());
        assertEquals(1L, response.departmentId());
        assertEquals(1L, response.semesterId());
        assertTrue(response.active());
    }
    @Test
    void getAcademicGroupById_shouldRejectUnknownId() {
        when(academicGroupRepository.findById(999L))
                .thenReturn(Optional.empty());
        assertThrows(
                AcademicGroupNotFoundException.class,
                () -> academicGroupService.getAcademicGroupById(999L)
        );
    }
    @Test
    void getAcademicGroupById_shouldRejectInvalidId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> academicGroupService.getAcademicGroupById(0L)
        );
        verifyNoInteractions(academicGroupRepository);
    }
    private void prepareDepartmentChange() {
        ReflectionTestUtils.setField(academicGroup, "id", 10L);
        Department anotherDepartment = new Department();
        ReflectionTestUtils.setField(anotherDepartment, "id", 2L);
        anotherDepartment.setDepartmentCode("ECE");
        anotherDepartment.setDepartmentName("Electronics and Communication");
        anotherDepartment.setActive(true);
        when(academicGroupRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(academicGroup));
        when(departmentRepository.findById(2L))
                .thenReturn(Optional.of(anotherDepartment));
        when(semesterRepository.findById(1L))
                .thenReturn(Optional.of(semester));
    }
    // ============================================================
    // UPDATE ACADEMIC GROUP
    // ============================================================
    @Test
    void updateAcademicGroup_shouldUpdateSuccessfully() {
        ReflectionTestUtils.setField(academicGroup, "id", 10L);
        Department anotherDepartment = new Department();
        ReflectionTestUtils.setField(anotherDepartment, "id", 2L);
        anotherDepartment.setDepartmentCode("ECE");
        anotherDepartment.setDepartmentName("Electronics and Communication");
        anotherDepartment.setActive(true);
        when(academicGroupRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(academicGroup));
        when(departmentRepository.findById(2L))
                .thenReturn(Optional.of(anotherDepartment));
        when(semesterRepository.findById(1L))
                .thenReturn(Optional.of(semester));
        when(academicGroupRepository.findByDepartmentIdAndSemesterId(2L, 1L))
                .thenReturn(Optional.empty());
        when(academicGroupRepository.saveAndFlush(any(AcademicGroup.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        AcademicGroupResponseDTO response =
                academicGroupService.updateAcademicGroup(
                        10L,
                        new AcademicGroupRequestDTO(2L, 1L)
                );
        assertEquals(10L, response.id());
        assertEquals(2L, response.departmentId());
        assertEquals("ECE", response.departmentCode());
        verify(academicGroupRepository).findByIdForUpdate(10L);
    }
    @Test
    void updateAcademicGroup_shouldRejectChangeWhenEnrollmentsExist() {
        prepareDepartmentChange();
        when(studentEnrollmentRepository.existsByAcademicGroup_Id(10L))
                .thenReturn(true);
        assertThrows(
                AcademicGroupInUseException.class,
                () -> academicGroupService.updateAcademicGroup(
                        10L, new AcademicGroupRequestDTO(2L, 1L)
                )
        );
        verify(academicGroupRepository, never())
                .saveAndFlush(any(AcademicGroup.class));
    }
    @Test
    void updateAcademicGroup_shouldRejectChangeWhenSubjectOfferingsExist() {
        prepareDepartmentChange();
        when(academicGroupSubjectRepository.existsByAcademicGroup_Id(10L))
                .thenReturn(true);
        assertThrows(
                AcademicGroupInUseException.class,
                () -> academicGroupService.updateAcademicGroup(
                        10L, new AcademicGroupRequestDTO(2L, 1L)
                )
        );
        verify(academicGroupRepository, never())
                .saveAndFlush(any(AcademicGroup.class));
    }
    @Test
    void updateAcademicGroup_shouldRejectChangeWhenAssignmentsExist() {
        prepareDepartmentChange();
        when(assignmentRepository.existsByAcademicGroup_Id(10L))
                .thenReturn(true);
        assertThrows(
                AcademicGroupInUseException.class,
                () -> academicGroupService.updateAcademicGroup(
                        10L, new AcademicGroupRequestDTO(2L, 1L)
                )
        );
        verify(academicGroupRepository, never())
                .saveAndFlush(any(AcademicGroup.class));
    }
    @Test
    void updateAcademicGroup_shouldAllowUnchangedGroupEvenWhenDependenciesExist() {
        ReflectionTestUtils.setField(academicGroup, "id", 10L);
        when(academicGroupRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(academicGroup));
        when(departmentRepository.findById(1L))
                .thenReturn(Optional.of(department));
        when(semesterRepository.findById(1L))
                .thenReturn(Optional.of(semester));
        when(academicGroupRepository.findByDepartmentIdAndSemesterId(1L, 1L))
                .thenReturn(Optional.of(academicGroup));
        when(academicGroupRepository.saveAndFlush(any(AcademicGroup.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        AcademicGroupResponseDTO response =
                academicGroupService.updateAcademicGroup(10L, requestDTO);
        assertEquals(10L, response.id());
        verify(studentEnrollmentRepository, never())
                .existsByAcademicGroup_Id(any());
        verify(academicGroupSubjectRepository, never())
                .existsByAcademicGroup_Id(any());
        verify(assignmentRepository, never())
                .existsByAcademicGroup_Id(any());
    }
    @Test
    void updateAcademicGroup_shouldRejectUnknownGroup() {
        when(academicGroupRepository.findByIdForUpdate(999L))
                .thenReturn(Optional.empty());
        assertThrows(
                AcademicGroupNotFoundException.class,
                () -> academicGroupService.updateAcademicGroup(
                        999L, requestDTO
                )
        );
    }
    @Test
    void updateAcademicGroup_shouldRejectDuplicateCombination() {
        ReflectionTestUtils.setField(academicGroup, "id", 10L);
        AcademicGroup anotherGroup = new AcademicGroup();
        ReflectionTestUtils.setField(anotherGroup, "id", 20L);
        when(academicGroupRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(academicGroup));
        when(departmentRepository.findById(1L))
                .thenReturn(Optional.of(department));
        when(semesterRepository.findById(1L))
                .thenReturn(Optional.of(semester));
        when(academicGroupRepository.findByDepartmentIdAndSemesterId(1L, 1L))
                .thenReturn(Optional.of(anotherGroup));
        assertThrows(
                AcademicGroupAlreadyExistsException.class,
                () -> academicGroupService.updateAcademicGroup(
                        10L, requestDTO
                )
        );
        verify(academicGroupRepository, never())
                .saveAndFlush(any(AcademicGroup.class));
    }
    @Test
    void updateAcademicGroup_shouldAllowInactiveParentsForInactiveGroup() {
        ReflectionTestUtils.setField(academicGroup, "id", 10L);
        academicGroup.setActive(false);
        department.setActive(false);
        semester.setActive(false);
        when(academicGroupRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(academicGroup));
        when(departmentRepository.findById(1L))
                .thenReturn(Optional.of(department));
        when(semesterRepository.findById(1L))
                .thenReturn(Optional.of(semester));
        when(academicGroupRepository.findByDepartmentIdAndSemesterId(1L, 1L))
                .thenReturn(Optional.of(academicGroup));
        when(academicGroupRepository.saveAndFlush(any(AcademicGroup.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        AcademicGroupResponseDTO response =
                academicGroupService.updateAcademicGroup(10L, requestDTO);
        assertEquals(10L, response.id());
        assertFalse(response.active());
    }
    // ============================================================
    // CLASS TEACHER ASSIGNMENT
    // ============================================================
    @Test
    void assignClassTeacher_shouldAssignActiveTeacher() {
        ReflectionTestUtils.setField(academicGroup, "id", 10L);
        when(academicGroupRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(academicGroup));
        when(teacherRepository.findByIdForUpdate(4L))
                .thenReturn(Optional.of(teacher));
        when(academicGroupRepository.findByClassTeacherId(4L))
                .thenReturn(Optional.empty());
        when(academicGroupRepository.saveAndFlush(any(AcademicGroup.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        AcademicGroupResponseDTO response =
                academicGroupService.assignClassTeacher(10L, 4L);
        assertEquals(4L, response.classTeacherId());
        assertEquals("Rahul Kumar", response.classTeacherName());
        assertEquals("rahul@example.com", response.classTeacherEmail());
    }
    @Test
    void assignClassTeacher_shouldRejectUnknownGroup() {
        when(academicGroupRepository.findByIdForUpdate(999L))
                .thenReturn(Optional.empty());
        assertThrows(
                AcademicGroupNotFoundException.class,
                () -> academicGroupService.assignClassTeacher(999L, 4L)
        );
    }
    @Test
    void assignClassTeacher_shouldRejectUnknownTeacher() {
        when(academicGroupRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(academicGroup));
        when(teacherRepository.findByIdForUpdate(999L))
                .thenReturn(Optional.empty());
        assertThrows(
                TeacherNotFoundException.class,
                () -> academicGroupService.assignClassTeacher(10L, 999L)
        );
        verify(academicGroupRepository, never())
                .saveAndFlush(any(AcademicGroup.class));
    }
    @Test
    void assignClassTeacher_shouldRejectInactiveTeacher() {
        teacher.setActive(false);
        when(academicGroupRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(academicGroup));
        when(teacherRepository.findByIdForUpdate(4L))
                .thenReturn(Optional.of(teacher));
        assertThrows(
                IllegalArgumentException.class,
                () -> academicGroupService.assignClassTeacher(10L, 4L)
        );
        verify(academicGroupRepository, never())
                .saveAndFlush(any(AcademicGroup.class));
    }
    @Test
    void assignClassTeacher_shouldRejectTeacherAssignedToAnotherGroup() {
        ReflectionTestUtils.setField(academicGroup, "id", 10L);
        AcademicGroup anotherGroup = new AcademicGroup();
        ReflectionTestUtils.setField(anotherGroup, "id", 20L);
        when(academicGroupRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(academicGroup));
        when(teacherRepository.findByIdForUpdate(4L))
                .thenReturn(Optional.of(teacher));
        when(academicGroupRepository.findByClassTeacherId(4L))
                .thenReturn(Optional.of(anotherGroup));
        assertThrows(
                ClassTeacherAlreadyAssignedException.class,
                () -> academicGroupService.assignClassTeacher(10L, 4L)
        );
        verify(academicGroupRepository, never())
                .saveAndFlush(any(AcademicGroup.class));
    }
    @Test
    void assignClassTeacher_shouldAllowSameTeacherOnSameGroup() {
        ReflectionTestUtils.setField(academicGroup, "id", 10L);
        academicGroup.setClassTeacher(teacher);
        when(academicGroupRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(academicGroup));
        when(teacherRepository.findByIdForUpdate(4L))
                .thenReturn(Optional.of(teacher));
        when(academicGroupRepository.findByClassTeacherId(4L))
                .thenReturn(Optional.of(academicGroup));
        when(academicGroupRepository.saveAndFlush(any(AcademicGroup.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        AcademicGroupResponseDTO response =
                academicGroupService.assignClassTeacher(10L, 4L);
        assertEquals(4L, response.classTeacherId());
    }
    @Test
    void assignClassTeacher_shouldUnassignTeacherWhenIdIsNull() {
        ReflectionTestUtils.setField(academicGroup, "id", 10L);
        academicGroup.setClassTeacher(teacher);
        when(academicGroupRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(academicGroup));
        when(academicGroupRepository.saveAndFlush(any(AcademicGroup.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        AcademicGroupResponseDTO response =
                academicGroupService.assignClassTeacher(10L, null);
        assertNull(response.classTeacherId());
        assertNull(response.classTeacherName());
        assertNull(response.classTeacherEmail());
        assertNull(academicGroup.getClassTeacher());
        verifyNoInteractions(teacherRepository);
    }
    @Test
    void assignClassTeacher_shouldTranslateConcurrentTeacherAssignmentViolation() {
        ReflectionTestUtils.setField(academicGroup, "id", 10L);
        when(academicGroupRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(academicGroup));
        when(teacherRepository.findByIdForUpdate(4L))
                .thenReturn(Optional.of(teacher));
        when(academicGroupRepository.findByClassTeacherId(4L))
                .thenReturn(Optional.empty());
        ConstraintViolationException violation =
                new ConstraintViolationException(
                        "Duplicate class teacher",
                        null,
                        "uk_academic_group_class_teacher"
                );
        when(academicGroupRepository.saveAndFlush(any(AcademicGroup.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "Database constraint violation",
                        violation
                ));
        assertThrows(
                ClassTeacherAlreadyAssignedException.class,
                () -> academicGroupService.assignClassTeacher(10L, 4L)
        );
    }
    @Test
    void assignClassTeacher_shouldRejectInvalidTeacherId() {
        when(academicGroupRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(academicGroup));
        assertThrows(
                IllegalArgumentException.class,
                () -> academicGroupService.assignClassTeacher(10L, 0L)
        );
        verifyNoInteractions(teacherRepository);
    }
    // ============================================================
    // ACADEMIC GROUP STATUS
    // ============================================================
    @Test
    void updateAcademicGroupStatus_shouldDeactivateGroup() {
        ReflectionTestUtils.setField(academicGroup, "id", 10L);
        when(academicGroupRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(academicGroup));
        when(academicGroupRepository.saveAndFlush(any(AcademicGroup.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        AcademicGroupResponseDTO response =
                academicGroupService.updateAcademicGroupStatus(10L, false);
        assertFalse(response.active());
        verify(academicGroupRepository).saveAndFlush(academicGroup);
    }
    @Test
    void updateAcademicGroupStatus_shouldActivateGroup() {
        ReflectionTestUtils.setField(academicGroup, "id", 10L);
        academicGroup.setActive(false);
        when(academicGroupRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(academicGroup));
        when(academicGroupRepository.saveAndFlush(any(AcademicGroup.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        AcademicGroupResponseDTO response =
                academicGroupService.updateAcademicGroupStatus(10L, true);
        assertTrue(response.active());
    }
    @Test
    void updateAcademicGroupStatus_shouldRejectActivationWithInactiveDepartment() {
        ReflectionTestUtils.setField(academicGroup, "id", 10L);
        department.setActive(false);
        when(academicGroupRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(academicGroup));
        assertThrows(
                IllegalArgumentException.class,
                () -> academicGroupService.updateAcademicGroupStatus(10L, true)
        );
        verify(academicGroupRepository, never())
                .saveAndFlush(any(AcademicGroup.class));
    }
    @Test
    void updateAcademicGroupStatus_shouldRejectActivationWithInactiveSemester() {
        ReflectionTestUtils.setField(academicGroup, "id", 10L);
        semester.setActive(false);
        when(academicGroupRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(academicGroup));
        assertThrows(
                IllegalArgumentException.class,
                () -> academicGroupService.updateAcademicGroupStatus(10L, true)
        );
        verify(academicGroupRepository, never())
                .saveAndFlush(any(AcademicGroup.class));
    }
    @Test
    void updateAcademicGroupStatus_shouldRejectUnknownGroup() {
        when(academicGroupRepository.findByIdForUpdate(999L))
                .thenReturn(Optional.empty());
        assertThrows(
                AcademicGroupNotFoundException.class,
                () -> academicGroupService.updateAcademicGroupStatus(999L, false)
        );
    }
    // ============================================================
    // FILTER ACADEMIC GROUPS
    // ============================================================
    @Test
    void getAcademicGroupsByDepartment_shouldReturnGroups() {
        ReflectionTestUtils.setField(academicGroup, "id", 10L);
        Page<AcademicGroup> groupPage = new PageImpl<>(
                List.of(academicGroup),
                PageRequest.of(0, 5),
                1
        );
        when(departmentRepository.findById(1L))
                .thenReturn(Optional.of(department));
        when(academicGroupRepository.findByDepartmentId(
                eq(1L), any(PageRequest.class)
        )).thenReturn(groupPage);
        Page<AcademicGroupResponseDTO> response =
                academicGroupService.getAcademicGroupsByDepartment(
                        1L, 0, 5, "id", "asc"
                );
        assertEquals(1, response.getTotalElements());
        assertEquals(10L, response.getContent().get(0).id());
    }
    @Test
    void getAcademicGroupsByDepartment_shouldRejectUnknownDepartment() {
        when(departmentRepository.findById(999L))
                .thenReturn(Optional.empty());
        assertThrows(
                DepartmentNotFoundException.class,
                () -> academicGroupService.getAcademicGroupsByDepartment(
                        999L, 0, 5, "id", "asc"
                )
        );
        verify(academicGroupRepository, never())
                .findByDepartmentId(anyLong(), any(PageRequest.class));
    }
    @Test
    void getAcademicGroupsBySemester_shouldReturnGroups() {
        ReflectionTestUtils.setField(academicGroup, "id", 10L);
        Page<AcademicGroup> groupPage = new PageImpl<>(
                List.of(academicGroup),
                PageRequest.of(0, 5),
                1
        );
        when(semesterRepository.findById(1L))
                .thenReturn(Optional.of(semester));
        when(academicGroupRepository.findBySemesterId(
                eq(1L), any(PageRequest.class)
        )).thenReturn(groupPage);
        Page<AcademicGroupResponseDTO> response =
                academicGroupService.getAcademicGroupsBySemester(
                        1L, 0, 5, "id", "asc"
                );
        assertEquals(1, response.getTotalElements());
        assertEquals(10L, response.getContent().get(0).id());
    }
    @Test
    void getAcademicGroupsBySemester_shouldRejectUnknownSemester() {
        when(semesterRepository.findById(999L))
                .thenReturn(Optional.empty());
        assertThrows(
                SemesterNotFoundException.class,
                () -> academicGroupService.getAcademicGroupsBySemester(
                        999L, 0, 5, "id", "asc"
                )
        );
        verify(academicGroupRepository, never())
                .findBySemesterId(anyLong(), any(PageRequest.class));
    }
}