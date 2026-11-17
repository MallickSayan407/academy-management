package com.subrata.studentmanagement.repository;
import com.subrata.studentmanagement.entity.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
@DataJpaTest
@ActiveProfiles("test")
class AttendanceRepositoryTest {
    @Autowired
    private AttendanceRepository attendanceRepository;
    @Autowired
    private EntityManager entityManager;
    private Student student;
    private StudentEnrollment enrollment;
    private AcademicGroup academicGroup;
    private final LocalDate attendanceDate =
            LocalDate.of(2026, 7, 1);
    @BeforeEach
    void setUp() {
        Department department = new Department();
        department.setDepartmentCode("CSE");
        department.setDepartmentName("Computer Science");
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
        academicGroup = new AcademicGroup();
        academicGroup.setDepartment(department);
        academicGroup.setSemester(semester);
        academicGroup.setActive(true);
        entityManager.persist(academicGroup);
        student = new Student(
                "Test Student",
                "attendance-test@example.com",
                "CSE",
                1,
                "9876543210"
        );
        entityManager.persist(student);
        enrollment = new StudentEnrollment();
        enrollment.setStudent(student);
        enrollment.setAcademicGroup(academicGroup);
        enrollment.setEnrollmentDate(
                LocalDate.of(2026, 4, 1));
        enrollment.setStatus(StudentEnrollmentStatus.ACTIVE);
        entityManager.persist(enrollment);
        entityManager.flush();
        entityManager.clear();
    }
    private Attendance createAttendance(
            LocalDate date,
            AttendanceStatus status,
            String remarks) {
        Attendance attendance = new Attendance();
        attendance.setStudent(entityManager.find(
                Student.class, student.getId()));
        attendance.setStudentEnrollment(entityManager.find(
                StudentEnrollment.class, enrollment.getId()));
        attendance.setAttendanceDate(date);
        attendance.setStatus(status);
        attendance.setRemarks(remarks);
        attendance.setRecordedBy("admin01");
        return attendanceRepository.saveAndFlush(attendance);
    }
    @Test
    void save_shouldPersistAttendanceWithEnrollment() {
        Attendance saved = createAttendance(
                attendanceDate,
                AttendanceStatus.PRESENT,
                "On time"
        );
        assertNotNull(saved.getId());
        entityManager.clear();
        Attendance result = attendanceRepository
                .findById(saved.getId())
                .orElseThrow();
        assertEquals(student.getId(),
                result.getStudent().getId());
        assertEquals(enrollment.getId(),
                result.getStudentEnrollment().getId());
        assertEquals(AttendanceStatus.PRESENT,
                result.getStatus());
        assertNotNull(result.getRecordedAt());
    }
    @Test
    void findByStudentEnrollmentGroup_shouldReturnGroupAttendance() {
        createAttendance(
                attendanceDate,
                AttendanceStatus.PRESENT,
                "Present"
        );
        List<Attendance> result = attendanceRepository
                .findByStudentEnrollment_AcademicGroup_IdOrderByAttendanceDateDesc(
                        academicGroup.getId()
                );
        assertEquals(1, result.size());
        assertEquals(AttendanceStatus.PRESENT,
                result.get(0).getStatus());
    }
    @Test
    void findByStudentEnrollmentGroupAndDateRange_shouldFilterDates() {
        createAttendance(
                LocalDate.of(2026, 7, 1),
                AttendanceStatus.PRESENT,
                "First day"
        );
        createAttendance(
                LocalDate.of(2026, 7, 2),
                AttendanceStatus.LATE,
                "Second day"
        );
        List<Attendance> result = attendanceRepository
                .findByStudentEnrollment_AcademicGroup_IdAndAttendanceDateBetweenOrderByAttendanceDateDesc(
                        academicGroup.getId(),
                        LocalDate.of(2026, 7, 2),
                        LocalDate.of(2026, 7, 2)
                );
        assertEquals(1, result.size());
        assertEquals(LocalDate.of(2026, 7, 2),
                result.get(0).getAttendanceDate());
    }
    @Test
    void findByIdAndAcademicGroup_shouldReturnMatchingAttendance() {
        Attendance saved = createAttendance(
                attendanceDate,
                AttendanceStatus.PRESENT,
                "Present"
        );
        assertTrue(attendanceRepository
                .findByIdAndStudentEnrollment_AcademicGroup_Id(
                        saved.getId(),
                        academicGroup.getId()
                ).isPresent());
        assertTrue(attendanceRepository
                .findByIdAndStudentEnrollment_AcademicGroup_Id(
                        saved.getId(),
                        -999L
                ).isEmpty());
    }
    @Test
    void findByEnrollment_shouldReturnEnrollmentAttendance() {
        createAttendance(
                attendanceDate,
                AttendanceStatus.PRESENT,
                "Present"
        );
        List<Attendance> result = attendanceRepository
                .findByStudentEnrollment_IdOrderByAttendanceDateDesc(
                        enrollment.getId()
                );
        assertEquals(1, result.size());
        assertEquals(enrollment.getId(),
                result.get(0).getStudentEnrollment().getId());
    }
    @Test
    void findByStudentAndDateRange_shouldReturnStudentAttendance() {
        createAttendance(
                attendanceDate,
                AttendanceStatus.PRESENT,
                "Present"
        );
        List<Attendance> result = attendanceRepository
                .findByStudent_IdAndAttendanceDateBetweenOrderByAttendanceDateDesc(
                        student.getId(),
                        LocalDate.of(2026, 7, 1),
                        LocalDate.of(2026, 7, 31)
                );
        assertEquals(1, result.size());
    }
    @Test
    void duplicateStudentAndDate_shouldViolateOriginalUniqueConstraint() {
        createAttendance(
                attendanceDate,
                AttendanceStatus.PRESENT,
                "Original"
        );
        Attendance duplicate = new Attendance();
        duplicate.setStudent(entityManager.find(
                Student.class, student.getId()));
        duplicate.setStudentEnrollment(entityManager.find(
                StudentEnrollment.class, enrollment.getId()));
        duplicate.setAttendanceDate(attendanceDate);
        duplicate.setStatus(AttendanceStatus.ABSENT);
        duplicate.setRecordedBy("admin01");
        assertThrows(
                DataIntegrityViolationException.class,
                () -> attendanceRepository.saveAndFlush(duplicate)
        );
    }
    @Test
    void duplicateEnrollmentAndDate_shouldViolateV9UniqueConstraint() {
        createAttendance(
                attendanceDate,
                AttendanceStatus.PRESENT,
                "Original"
        );
        Student secondStudent = new Student(
                "Second Test Student",
                "attendance-second-test@example.com",
                "CSE",
                1,
                "9876543211"
        );
        entityManager.persist(secondStudent);
        entityManager.flush();
        Attendance duplicate = new Attendance();
        duplicate.setStudent(secondStudent);
        duplicate.setStudentEnrollment(entityManager.find(
                StudentEnrollment.class, enrollment.getId()));
        duplicate.setAttendanceDate(attendanceDate);
        duplicate.setStatus(AttendanceStatus.ABSENT);
        duplicate.setRecordedBy("admin01");
        assertThrows(
                DataIntegrityViolationException.class,
                () -> attendanceRepository.saveAndFlush(duplicate)
        );
    }    @Test
    void legacyAttendanceWithoutEnrollment_shouldRemainPersistable() {
        Attendance legacy = new Attendance();
        legacy.setStudent(entityManager.find(
                Student.class, student.getId()));
        legacy.setStudentEnrollment(null);
        legacy.setAttendanceDate(attendanceDate);
        legacy.setStatus(AttendanceStatus.PRESENT);
        legacy.setRecordedBy("legacy-import");
        Attendance saved =
                attendanceRepository.saveAndFlush(legacy);
        assertNotNull(saved.getId());
        assertNull(saved.getStudentEnrollment());
    }
}