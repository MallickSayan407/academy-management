package com.subrata.studentmanagement.repository;
import com.subrata.studentmanagement.entity.AcademicGroup;
import com.subrata.studentmanagement.entity.AcademicSession;
import com.subrata.studentmanagement.entity.Department;
import com.subrata.studentmanagement.entity.Semester;
import com.subrata.studentmanagement.entity.Teacher;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
@DataJpaTest
@ActiveProfiles("test")
class AcademicGroupRepositoryTest {
    @Autowired
    private AcademicGroupRepository academicGroupRepository;
    @Autowired
    private EntityManager entityManager;
    private AcademicGroup academicGroup;
    private Teacher assignedTeacher;
    private Teacher otherTeacher;
    @BeforeEach
    void setUp() {
        Department department = new Department();
        department.setDepartmentCode("LOCKTEST");
        department.setDepartmentName("Lock Test Department");
        department.setActive(true);
        entityManager.persist(department);
        AcademicSession session = new AcademicSession();
        session.setSessionName("2026-2027");
        session.setStartDate(LocalDate.of(2026, 4, 1));
        session.setEndDate(LocalDate.of(2027, 3, 31));
        session.setActive(true);
        entityManager.persist(session);
        Semester semester = new Semester();
        semester.setAcademicSession(session);
        semester.setSemesterNumber(1);
        semester.setSemesterName("Semester 1");
        semester.setStartDate(LocalDate.of(2026, 4, 1));
        semester.setEndDate(LocalDate.of(2026, 9, 30));
        semester.setActive(true);
        entityManager.persist(semester);
        assignedTeacher = createTeacher(
                "Assigned Teacher", "assigned-lock-test@example.com");
        otherTeacher = createTeacher(
                "Other Teacher", "other-lock-test@example.com");
        academicGroup = new AcademicGroup();
        academicGroup.setDepartment(department);
        academicGroup.setSemester(semester);
        academicGroup.setClassTeacher(assignedTeacher);
        academicGroup.setActive(true);
        entityManager.persist(academicGroup);
        entityManager.flush();
        entityManager.clear();
    }
    private Teacher createTeacher(String name, String email) {
        Teacher teacher = new Teacher();
        teacher.setName(name);
        teacher.setEmail(email);
        teacher.setSubject("Computer Science");
        teacher.setDepartment("LOCKTEST");
        teacher.setActive(true);
        entityManager.persist(teacher);
        return teacher;
    }
    @Test
    void shouldReturnActiveGroupForCurrentlyAssignedTeacher() {
        var result = academicGroupRepository.findActiveAssignedGroupForUpdate(
                academicGroup.getId(), assignedTeacher.getId());
        assertTrue(result.isPresent());
        assertEquals(assignedTeacher.getId(),
                result.orElseThrow().getClassTeacher().getId());
        assertTrue(result.orElseThrow().isActive());
    }
    @Test
    void shouldNotReturnDeactivatedGroup() {
        AcademicGroup group = entityManager.find(
                AcademicGroup.class, academicGroup.getId());
        group.setActive(false);
        entityManager.flush();
        entityManager.clear();
        var result = academicGroupRepository.findActiveAssignedGroupForUpdate(
                academicGroup.getId(), assignedTeacher.getId());
        assertTrue(result.isEmpty());
    }
    @Test
    void shouldNotReturnGroupAfterTeacherReassignment() {
        AcademicGroup group = entityManager.find(
                AcademicGroup.class, academicGroup.getId());
        Teacher replacement = entityManager.find(
                Teacher.class, otherTeacher.getId());
        group.setClassTeacher(replacement);
        entityManager.flush();
        entityManager.clear();
        var result = academicGroupRepository.findActiveAssignedGroupForUpdate(
                academicGroup.getId(), assignedTeacher.getId());
        assertTrue(result.isEmpty());
    }
}