package com.subrata.studentmanagement.service.impl;
import com.subrata.studentmanagement.dto.AcademicGroupSubjectRequestDTO;
import com.subrata.studentmanagement.dto.SubjectRequestDTO;
import com.subrata.studentmanagement.entity.AcademicGroup;
import com.subrata.studentmanagement.entity.AcademicGroupSubject;
import com.subrata.studentmanagement.entity.AcademicSession;
import com.subrata.studentmanagement.entity.Department;
import com.subrata.studentmanagement.entity.Semester;
import com.subrata.studentmanagement.entity.Subject;
import com.subrata.studentmanagement.entity.Teacher;
import com.subrata.studentmanagement.exception.AcademicGroupSubjectAlreadyExistsException;
import com.subrata.studentmanagement.exception.SubjectAlreadyExistsException;
import com.subrata.studentmanagement.repository.AcademicGroupRepository;
import com.subrata.studentmanagement.repository.AcademicGroupSubjectRepository;
import com.subrata.studentmanagement.repository.SubjectRepository;
import com.subrata.studentmanagement.repository.TeacherRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class SubjectManagementServiceImplTest {
    @Mock
    private SubjectRepository subjectRepository;
    @Mock
    private AcademicGroupSubjectRepository offeringRepository;
    @Mock
    private AcademicGroupRepository academicGroupRepository;
    @Mock
    private TeacherRepository teacherRepository;
    @InjectMocks
    private SubjectManagementServiceImpl service;
    private Department department;
    private AcademicSession session;
    private Semester semester;
    private AcademicGroup group;
    private Teacher teacher;
    private Subject subject;
    @BeforeEach
    void setUp() {
        department = new Department();
        department.setId(2L);
        department.setDepartmentCode("CSE");
        department.setDepartmentName("Computer Science");
        department.setActive(true);
        session = new AcademicSession();
        session.setId(1L);
        session.setSessionName("2026-2027");
        session.setActive(true);
        semester = new Semester();
        semester.setId(3L);
        semester.setSemesterNumber(2);
        semester.setSemesterName("Semester 2");
        semester.setAcademicSession(session);
        semester.setActive(true);
        group = new AcademicGroup();
        ReflectionTestUtils.setField(group, "id", 20L);
        group.setDepartment(department);
        group.setSemester(semester);
        group.setActive(true);
        teacher = new Teacher();
        teacher.setId(4L);
        teacher.setName("Rahul Kumar");
        teacher.setDepartment("CSE");
        teacher.setDepartmentRecord(department);
        teacher.setActive(true);
        subject = new Subject();
        ReflectionTestUtils.setField(subject, "id", 10L);
        subject.setSubjectCode("CS201");
        subject.setSubjectName("Data Structures");
        subject.setActive(true);
    }
    @Test
    void createSubject_shouldNormalizeCodeAndFields() {
        SubjectRequestDTO request = new SubjectRequestDTO(
                " cs201 ",
                " Data Structures ",
                " Core subject "
        );
        when(subjectRepository.findBySubjectCodeIgnoreCase("CS201"))
                .thenReturn(Optional.empty());
        when(subjectRepository.saveAndFlush(any(Subject.class)))
                .thenAnswer(invocation -> {
                    Subject saved = invocation.getArgument(0);
                    return saved;
                });
        var response = service.createSubject(request);
        assertEquals("CS201", response.subjectCode());
        assertEquals("Data Structures", response.subjectName());
        assertEquals("Core subject", response.description());
        assertTrue(response.active());
        verify(subjectRepository).saveAndFlush(argThat(saved ->
                "CS201".equals(saved.getSubjectCode())
                        && "Data Structures".equals(saved.getSubjectName())
        ));
    }
    @Test
    void createSubject_shouldRejectDuplicateCode() {
        Subject existing = new Subject();
        existing.setSubjectCode("CS201");
        when(subjectRepository.findBySubjectCodeIgnoreCase("CS201"))
                .thenReturn(Optional.of(existing));
        assertThrows(
                SubjectAlreadyExistsException.class,
                () -> service.createSubject(new SubjectRequestDTO(
                        "cs201", "Data Structures", null
                ))
        );
        verify(subjectRepository, never()).saveAndFlush(any());
    }
    @Test
    void updateSubjectStatus_shouldRejectDeactivationWhenActiveOfferingsExist() {
        when(subjectRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(subject));
        when(offeringRepository.existsBySubject_IdAndActiveTrue(10L))
                .thenReturn(true);
        assertThrows(
                IllegalArgumentException.class,
                () -> service.updateSubjectStatus(10L, false)
        );
        verify(subjectRepository, never()).saveAndFlush(any());
    }
    @Test
    void assignSubjectToAcademicGroup_shouldSucceedForMatchingDepartment() {
        when(academicGroupRepository.findByIdForUpdate(20L))
                .thenReturn(Optional.of(group));
        when(subjectRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(subject));
        when(teacherRepository.findByIdForUpdate(4L))
                .thenReturn(Optional.of(teacher));
        when(offeringRepository.existsByAcademicGroup_IdAndSubject_Id(20L, 10L))
                .thenReturn(false);
        when(offeringRepository.saveAndFlush(any(AcademicGroupSubject.class)))
                .thenAnswer(invocation -> {
                    AcademicGroupSubject saved = invocation.getArgument(0);
                    return saved;
                });
        var response = service.assignSubjectToAcademicGroup(
                new AcademicGroupSubjectRequestDTO(20L, 10L, 4L)
        );
        assertEquals(20L, response.academicGroupId());
        assertEquals(10L, response.subjectId());
        assertEquals(4L, response.teacherId());
        assertTrue(response.active());
        verify(offeringRepository).saveAndFlush(any(AcademicGroupSubject.class));
    }
    @Test
    void assignSubjectToAcademicGroup_shouldRejectInactiveAcademicSession() {
        session.setActive(false);
        when(academicGroupRepository.findByIdForUpdate(20L))
                .thenReturn(Optional.of(group));
        when(subjectRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(subject));
        when(teacherRepository.findByIdForUpdate(4L))
                .thenReturn(Optional.of(teacher));
        assertThrows(
                IllegalArgumentException.class,
                () -> service.assignSubjectToAcademicGroup(
                        new AcademicGroupSubjectRequestDTO(20L, 10L, 4L)
                )
        );
        verify(offeringRepository, never()).saveAndFlush(any());
    }
    @Test
    void assignSubjectToAcademicGroup_shouldRejectInactiveSemester() {
        semester.setActive(false);
        when(academicGroupRepository.findByIdForUpdate(20L))
                .thenReturn(Optional.of(group));
        when(subjectRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(subject));
        when(teacherRepository.findByIdForUpdate(4L))
                .thenReturn(Optional.of(teacher));
        assertThrows(
                IllegalArgumentException.class,
                () -> service.assignSubjectToAcademicGroup(
                        new AcademicGroupSubjectRequestDTO(20L, 10L, 4L)
                )
        );
        verify(offeringRepository, never()).saveAndFlush(any());
    }
    @Test
    void assignSubjectToAcademicGroup_shouldRejectTeacherFromAnotherDepartment() {
        Department anotherDepartment = new Department();
        anotherDepartment.setId(9L);
        anotherDepartment.setActive(true);
        teacher.setDepartmentRecord(anotherDepartment);
        when(academicGroupRepository.findByIdForUpdate(20L))
                .thenReturn(Optional.of(group));
        when(subjectRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(subject));
        when(teacherRepository.findByIdForUpdate(4L))
                .thenReturn(Optional.of(teacher));
        assertThrows(
                IllegalArgumentException.class,
                () -> service.assignSubjectToAcademicGroup(
                        new AcademicGroupSubjectRequestDTO(20L, 10L, 4L)
                )
        );
        verify(offeringRepository, never()).saveAndFlush(any());
    }
    @Test
    void assignSubjectToAcademicGroup_shouldRejectTeacherWithoutDepartmentRelation() {
        teacher.setDepartmentRecord(null);
        when(academicGroupRepository.findByIdForUpdate(20L))
                .thenReturn(Optional.of(group));
        when(subjectRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(subject));
        when(teacherRepository.findByIdForUpdate(4L))
                .thenReturn(Optional.of(teacher));
        assertThrows(
                IllegalArgumentException.class,
                () -> service.assignSubjectToAcademicGroup(
                        new AcademicGroupSubjectRequestDTO(20L, 10L, 4L)
                )
        );
        verify(offeringRepository, never()).saveAndFlush(any());
    }
    @Test
    void assignSubjectToAcademicGroup_shouldRejectDuplicateOffering() {
        when(academicGroupRepository.findByIdForUpdate(20L))
                .thenReturn(Optional.of(group));
        when(subjectRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(subject));
        when(teacherRepository.findByIdForUpdate(4L))
                .thenReturn(Optional.of(teacher));
        when(offeringRepository.existsByAcademicGroup_IdAndSubject_Id(20L, 10L))
                .thenReturn(true);
        assertThrows(
                AcademicGroupSubjectAlreadyExistsException.class,
                () -> service.assignSubjectToAcademicGroup(
                        new AcademicGroupSubjectRequestDTO(20L, 10L, 4L)
                )
        );
        verify(offeringRepository, never()).saveAndFlush(any());
    }
    @Test
    void assignSubjectToAcademicGroup_shouldRejectInactiveTeacher() {
        teacher.setActive(false);
        when(academicGroupRepository.findByIdForUpdate(20L))
                .thenReturn(Optional.of(group));
        when(subjectRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(subject));
        when(teacherRepository.findByIdForUpdate(4L))
                .thenReturn(Optional.of(teacher));
        assertThrows(
                IllegalArgumentException.class,
                () -> service.assignSubjectToAcademicGroup(
                        new AcademicGroupSubjectRequestDTO(20L, 10L, 4L)
                )
        );
        verify(offeringRepository, never()).saveAndFlush(any());
    }
    @Test
    void assignSubjectToAcademicGroup_shouldRejectInactiveSubject() {
        subject.setActive(false);
        when(academicGroupRepository.findByIdForUpdate(20L))
                .thenReturn(Optional.of(group));
        when(subjectRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(subject));
        when(teacherRepository.findByIdForUpdate(4L))
                .thenReturn(Optional.of(teacher));
        assertThrows(
                IllegalArgumentException.class,
                () -> service.assignSubjectToAcademicGroup(
                        new AcademicGroupSubjectRequestDTO(20L, 10L, 4L)
                )
        );
        verify(offeringRepository, never()).saveAndFlush(any());
    }
    @Test
    void updateAcademicGroupSubjectStatus_shouldDeactivateOffering() {
        AcademicGroupSubject offering = new AcademicGroupSubject();
        offering.setAcademicGroup(group);
        offering.setSubject(subject);
        offering.setTeacher(teacher);
        offering.setActive(true);
        when(offeringRepository.findByIdForUpdate(30L))
                .thenReturn(Optional.of(offering));
        when(offeringRepository.saveAndFlush(any(AcademicGroupSubject.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        var response = service.updateAcademicGroupSubjectStatus(30L, false);
        assertFalse(response.active());
        verify(offeringRepository).saveAndFlush(offering);
    }
    @Test
    void updateAcademicGroupSubjectStatus_shouldRejectReactivationForInactiveSession() {
        session.setActive(false);
        AcademicGroupSubject offering = new AcademicGroupSubject();
        offering.setAcademicGroup(group);
        offering.setSubject(subject);
        offering.setTeacher(teacher);
        offering.setActive(false);
        when(offeringRepository.findByIdForUpdate(30L))
                .thenReturn(Optional.of(offering));
        when(subjectRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(subject));
        when(teacherRepository.findByIdForUpdate(4L))
                .thenReturn(Optional.of(teacher));
        assertThrows(
                IllegalArgumentException.class,
                () -> service.updateAcademicGroupSubjectStatus(30L, true)
        );
        verify(offeringRepository, never()).saveAndFlush(any());
    }
}