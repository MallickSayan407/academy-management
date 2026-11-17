package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.TeacherRequestDTO;
import com.subrata.studentmanagement.dto.TeacherResponseDTO;
import com.subrata.studentmanagement.entity.AcademicGroup;
import com.subrata.studentmanagement.entity.AcademicGroupSubject;
import com.subrata.studentmanagement.entity.Department;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.Teacher;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.TeacherEmailAlreadyExistsException;
import com.subrata.studentmanagement.exception.TeacherNotFoundException;
import com.subrata.studentmanagement.repository.AcademicGroupRepository;
import com.subrata.studentmanagement.repository.AcademicGroupSubjectRepository;
import com.subrata.studentmanagement.repository.DepartmentRepository;
import com.subrata.studentmanagement.repository.TeacherRepository;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class TeacherServiceImplTest {
    @Mock
    private TeacherRepository teacherRepository;
    @Mock
    private UserAccountRepository userAccountRepository;
    @Mock
    private DepartmentRepository departmentRepository;
    @Mock
    private AcademicGroupRepository academicGroupRepository;
    @Mock
    private AcademicGroupSubjectRepository academicGroupSubjectRepository;
    @InjectMocks
    private TeacherServiceImpl teacherService;
    private Teacher teacher;
    private Department department;
    private TeacherRequestDTO requestDTO;
    @BeforeEach
    void setUp() {
        department = new Department();
        department.setId(2L);
        department.setDepartmentCode("Science");
        department.setDepartmentName("Science");
        department.setActive(true);

        lenient().when(departmentRepository.findByDepartmentCodeIgnoreCase("Science"))
                .thenReturn(Optional.of(department));

        teacher = new Teacher();
        teacher.setId(4L);
        teacher.setName("Rahul Kumar");
        teacher.setEmail("rahul@example.com");
        teacher.setPhone("9123456789");
        teacher.setSubject("Mathematics");
        teacher.setQualification("M.Sc.");
        teacher.setJoiningDate(LocalDate.of(2024, 1, 10));
        teacher.setDepartment("Science");
        teacher.setDepartmentRecord(department);
        teacher.setActive(true);
        requestDTO = new TeacherRequestDTO(
                "Rahul Kumar",
                "rahul@example.com",
                "9123456789",
                "Mathematics",
                "M.Sc.",
                LocalDate.of(2024, 1, 10),
                "Science"
        );
    }
    // ============================================================
    // CREATE TEACHER
    // ============================================================
    @Test
    void createTeacher_shouldCreateTeacherSuccessfully() {
        when(teacherRepository.existsByEmail(requestDTO.email()))
                .thenReturn(false);
        when(teacherRepository.save(any(Teacher.class)))
                .thenReturn(teacher);
        TeacherResponseDTO response =
                teacherService.createTeacher(requestDTO);
        assertNotNull(response);
        assertEquals(4L, response.id());
        assertEquals("Rahul Kumar", response.name());
        assertEquals("rahul@example.com", response.email());
        assertEquals("Mathematics", response.subject());
        assertEquals("Science", response.department());
        assertTrue(response.active());
        verify(teacherRepository).existsByEmail(requestDTO.email());
        verify(teacherRepository).save(any(Teacher.class));
    }
    @Test
    void createTeacher_shouldNormalizeNameAndEmail() {
        TeacherRequestDTO input = new TeacherRequestDTO(
                "  Rahul Kumar  ",
                "  RAHUL@EXAMPLE.COM  ",
                "9123456789",
                " Mathematics ",
                " M.Sc. ",
                LocalDate.of(2024, 1, 10),
                " Science "
        );
        when(teacherRepository.existsByEmail("rahul@example.com"))
                .thenReturn(false);
        when(teacherRepository.save(any(Teacher.class)))
                .thenAnswer(invocation -> {
                    Teacher saved = invocation.getArgument(0);
                    saved.setId(4L);
                    return saved;
                });
        TeacherResponseDTO response =
                teacherService.createTeacher(input);
        assertEquals("Rahul Kumar", response.name());
        assertEquals("rahul@example.com", response.email());
        assertEquals("Mathematics", response.subject());
        assertEquals("Science", response.department());
    }
    // ============================================================
    // DUPLICATE EMAIL
    // ============================================================
    @Test
    void createTeacher_shouldRejectDuplicateEmail() {
        when(teacherRepository.existsByEmail(requestDTO.email()))
                .thenReturn(true);
        assertThrows(
                TeacherEmailAlreadyExistsException.class,
                () -> teacherService.createTeacher(requestDTO)
        );
        verify(teacherRepository, never()).save(any(Teacher.class));
    }
    @Test
    void createTeacher_shouldAllowMissingPhoneNumber() {
        TeacherRequestDTO input = new TeacherRequestDTO(
                "Rahul Kumar",
                "rahul@example.com",
                null,
                "Mathematics",
                "M.Sc.",
                LocalDate.of(2024, 1, 10),
                "Science"
        );
        when(teacherRepository.existsByEmail(input.email()))
                .thenReturn(false);
        when(teacherRepository.save(any(Teacher.class)))
                .thenAnswer(invocation -> {
                    Teacher saved = invocation.getArgument(0);
                    saved.setId(4L);
                    return saved;
                });
        TeacherResponseDTO response = teacherService.createTeacher(input);
        assertNull(response.phone());
        verify(teacherRepository).save(argThat(
                saved -> saved.getPhone() == null
        ));
    }
    @Test
    void updateTeacher_shouldConvertBlankPhoneToNull() {
        TeacherRequestDTO updateDTO = new TeacherRequestDTO(
                "Rahul Kumar",
                "rahul@example.com",
                "   ",
                "Physics",
                "M.Sc. Physics",
                LocalDate.of(2024, 1, 10),
                "Science"
        );
        when(teacherRepository.findByIdForUpdate(4L))
                .thenReturn(Optional.of(teacher));
        when(teacherRepository.findByEmail("rahul@example.com"))
                .thenReturn(Optional.of(teacher));
        when(teacherRepository.save(any(Teacher.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        TeacherResponseDTO response =
                teacherService.updateTeacher(4L, updateDTO);
        assertNull(response.phone());
        assertNull(teacher.getPhone());
        verify(teacherRepository).save(teacher);
    }
    // ============================================================
    // GET ALL TEACHERS
    // ============================================================
    @Test
    void getAllTeachers_shouldReturnPaginatedTeachers() {
        Page<Teacher> page = new PageImpl<>(
                List.of(teacher),
                PageRequest.of(0, 5),
                1
        );
        when(teacherRepository.findAll(any(PageRequest.class)))
                .thenReturn(page);
        Page<TeacherResponseDTO> response =
                teacherService.getAllTeachers(0, 5, "id", "asc");
        assertEquals(1, response.getContent().size());
        assertEquals(1, response.getTotalElements());
        assertEquals(1, response.getTotalPages());
        assertEquals(4L, response.getContent().get(0).id());
        verify(teacherRepository).findAll(any(PageRequest.class));
    }
    // ============================================================
    // INVALID PAGINATION
    // ============================================================
    @Test
    void getAllTeachers_shouldRejectNegativePage() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> teacherService.getAllTeachers(-1, 5, "id", "asc")
        );
        assertEquals(
                "Page number cannot be negative",
                exception.getMessage()
        );
        verifyNoInteractions(teacherRepository, userAccountRepository);
    }
    @Test
    void getAllTeachers_shouldRejectZeroPageSize() {
        assertThrows(
                IllegalArgumentException.class,
                () -> teacherService.getAllTeachers(0, 0, "id", "asc")
        );
        verifyNoInteractions(teacherRepository, userAccountRepository);
    }
    @Test
    void getAllTeachers_shouldRejectPageSizeGreaterThan100() {
        assertThrows(
                IllegalArgumentException.class,
                () -> teacherService.getAllTeachers(0, 101, "id", "asc")
        );
        verifyNoInteractions(teacherRepository, userAccountRepository);
    }
    @Test
    void getAllTeachers_shouldRejectInvalidSortField() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> teacherService.getAllTeachers(
                        0, 5, "invalid", "asc"
                )
        );
        assertEquals(
                "Invalid teacher sort field: invalid",
                exception.getMessage()
        );
        verifyNoInteractions(teacherRepository, userAccountRepository);
    }
    @Test
    void getAllTeachers_shouldRejectInvalidSortDirection() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> teacherService.getAllTeachers(
                        0, 5, "id", "random"
                )
        );
        assertEquals(
                "Sort direction must be either 'asc' or 'desc'",
                exception.getMessage()
        );
        verifyNoInteractions(teacherRepository, userAccountRepository);
    }
    // ============================================================
    // GET TEACHER BY ID
    // ============================================================
    @Test
    void getTeacherById_shouldReturnTeacher() {
        when(teacherRepository.findById(4L))
                .thenReturn(Optional.of(teacher));
        TeacherResponseDTO response =
                teacherService.getTeacherById(4L);
        assertNotNull(response);
        assertEquals(4L, response.id());
        assertEquals("Rahul Kumar", response.name());
        verify(teacherRepository).findById(4L);
    }
    @Test
    void getTeacherById_shouldThrowWhenTeacherDoesNotExist() {
        when(teacherRepository.findById(999L))
                .thenReturn(Optional.empty());
        TeacherNotFoundException exception = assertThrows(
                TeacherNotFoundException.class,
                () -> teacherService.getTeacherById(999L)
        );
        assertEquals(
                "Teacher with ID 999 not found",
                exception.getMessage()
        );
    }
    @Test
    void getTeacherById_shouldRejectInvalidId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> teacherService.getTeacherById(0L)
        );
        verifyNoInteractions(teacherRepository, userAccountRepository);
    }
    // ============================================================
    // UPDATE TEACHER
    // ============================================================
    @Test
    void updateTeacher_shouldUpdateSuccessfully() {
        TeacherRequestDTO updateDTO = new TeacherRequestDTO(
                "Rahul Kumar",
                "rahul@example.com",
                "9876543210",
                "Physics",
                "M.Sc. Physics",
                LocalDate.of(2024, 1, 10),
                "Science"
        );
        when(teacherRepository.findByIdForUpdate(4L))
                .thenReturn(Optional.of(teacher));
        when(teacherRepository.findByEmail("rahul@example.com"))
                .thenReturn(Optional.of(teacher));
        when(teacherRepository.save(any(Teacher.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        TeacherResponseDTO response =
                teacherService.updateTeacher(4L, updateDTO);
        assertEquals("Physics", response.subject());
        assertEquals("M.Sc. Physics", response.qualification());
        assertEquals("9876543210", response.phone());
        verify(teacherRepository).save(teacher);
    }
    @Test
    void updateTeacher_shouldRejectAnotherTeachersEmail() {
        Teacher anotherTeacher = new Teacher();
        anotherTeacher.setId(8L);
        anotherTeacher.setEmail("another@example.com");
        TeacherRequestDTO updateDTO = new TeacherRequestDTO(
                "Rahul Kumar",
                "another@example.com",
                "9876543210",
                "Physics",
                "M.Sc.",
                LocalDate.of(2024, 1, 10),
                "Science"
        );
        when(teacherRepository.findByIdForUpdate(4L))
                .thenReturn(Optional.of(teacher));
        when(teacherRepository.findByEmail("another@example.com"))
                .thenReturn(Optional.of(anotherTeacher));
        assertThrows(
                TeacherEmailAlreadyExistsException.class,
                () -> teacherService.updateTeacher(4L, updateDTO)
        );
        verify(teacherRepository, never()).save(any(Teacher.class));
    }
    @Test
    void updateTeacher_shouldThrowWhenTeacherDoesNotExist() {
        when(teacherRepository.findByIdForUpdate(999L))
                .thenReturn(Optional.empty());
        assertThrows(
                TeacherNotFoundException.class,
                () -> teacherService.updateTeacher(999L, requestDTO)
        );
        verify(teacherRepository, never()).save(any(Teacher.class));
    }
    // ============================================================
    // DEACTIVATE TEACHER
    // ============================================================
    @Test
    void updateTeacherStatus_shouldDisableLinkedAccountWhenDeactivated() {
        UserAccount account = new UserAccount(
                "t1001",
                "test-password-hash",
                Role.TEACHER
        );
        when(teacherRepository.findByIdForUpdate(4L))
                .thenReturn(Optional.of(teacher));
        when(teacherRepository.save(any(Teacher.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(userAccountRepository.findByTeacher_Id(4L))
                .thenReturn(Optional.of(account));
        TeacherResponseDTO response =
                teacherService.updateTeacherStatus(4L, false);
        assertFalse(response.active());
        assertFalse(account.isEnabled());
        verify(teacherRepository).save(teacher);
        verify(userAccountRepository).findByTeacher_Id(4L);
        verify(userAccountRepository).save(account);
    }
    @Test
    void updateTeacherStatus_shouldNotSaveAccountWhenNoAccountIsLinked() {
        when(teacherRepository.findByIdForUpdate(4L))
                .thenReturn(Optional.of(teacher));
        when(teacherRepository.save(any(Teacher.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(userAccountRepository.findByTeacher_Id(4L))
                .thenReturn(Optional.empty());
        TeacherResponseDTO response =
                teacherService.updateTeacherStatus(4L, false);
        assertFalse(response.active());
        verify(userAccountRepository).findByTeacher_Id(4L);
        verify(userAccountRepository, never()).save(any(UserAccount.class));
    }
    @Test
    void updateTeacherStatus_shouldRejectDeactivationWhenClassTeacherOfActiveGroup() {
        when(teacherRepository.findByIdForUpdate(4L))
                .thenReturn(Optional.of(teacher));
        when(academicGroupRepository.existsByClassTeacherIdAndActiveTrue(4L))
                .thenReturn(true);
        assertThrows(
                IllegalArgumentException.class,
                () -> teacherService.updateTeacherStatus(4L, false)
        );
        verify(teacherRepository, never()).save(any(Teacher.class));
        verifyNoInteractions(userAccountRepository);
        verify(academicGroupSubjectRepository, never())
                .existsByTeacher_IdAndActiveTrue(anyLong());
    }
    @Test
    void updateTeacherStatus_shouldRejectDeactivationWhenActiveSubjectOfferingsExist() {
        when(teacherRepository.findByIdForUpdate(4L))
                .thenReturn(Optional.of(teacher));
        when(academicGroupRepository.existsByClassTeacherIdAndActiveTrue(4L))
                .thenReturn(false);
        when(academicGroupSubjectRepository.existsByTeacher_IdAndActiveTrue(4L))
                .thenReturn(true);
        assertThrows(
                IllegalArgumentException.class,
                () -> teacherService.updateTeacherStatus(4L, false)
        );
        verify(teacherRepository, never()).save(any(Teacher.class));
        verifyNoInteractions(userAccountRepository);
    }    // ============================================================
    // REACTIVATE TEACHER
    // ============================================================
    @Test
    void updateTeacherStatus_shouldNotAutomaticallyEnableAccountOnReactivation() {
        teacher.setActive(false);
        UserAccount account = new UserAccount(
                "t1001",
                "test-password-hash",
                Role.TEACHER
        );
        account.setEnabled(false);
        when(teacherRepository.findByIdForUpdate(4L))
                .thenReturn(Optional.of(teacher));
        when(teacherRepository.save(any(Teacher.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        TeacherResponseDTO response =
                teacherService.updateTeacherStatus(4L, true);
        assertTrue(response.active());
        assertFalse(account.isEnabled());
        verify(teacherRepository).save(teacher);
        verifyNoInteractions(userAccountRepository);
    }
    @Test
    void updateTeacherStatus_shouldThrowWhenTeacherDoesNotExist() {
        when(teacherRepository.findByIdForUpdate(999L))
                .thenReturn(Optional.empty());
        assertThrows(
                TeacherNotFoundException.class,
                () -> teacherService.updateTeacherStatus(999L, false)
        );
        verify(teacherRepository, never()).save(any(Teacher.class));
        verifyNoInteractions(userAccountRepository);
    }
}