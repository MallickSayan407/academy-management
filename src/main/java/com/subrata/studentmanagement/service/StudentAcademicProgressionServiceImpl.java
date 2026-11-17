package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.StudentAcademicProgressionRequestDTO;
import com.subrata.studentmanagement.dto.StudentAcademicProgressionResponseDTO;
import com.subrata.studentmanagement.dto.StudentAcademicProgressionUpdateDTO;
import com.subrata.studentmanagement.entity.AcademicGroup;
import com.subrata.studentmanagement.entity.AcademicProgressionResult;
import com.subrata.studentmanagement.entity.Department;
import com.subrata.studentmanagement.entity.Semester;
import com.subrata.studentmanagement.entity.Student;
import com.subrata.studentmanagement.entity.StudentAcademicProgression;
import com.subrata.studentmanagement.entity.StudentEnrollment;
import com.subrata.studentmanagement.entity.StudentEnrollmentStatus;
import com.subrata.studentmanagement.exception.StudentAcademicProgressionAlreadyExistsException;
import com.subrata.studentmanagement.exception.StudentAcademicProgressionNotFoundException;
import com.subrata.studentmanagement.exception.StudentEnrollmentNotCompletedException;
import com.subrata.studentmanagement.exception.StudentEnrollmentNotFoundException;
import com.subrata.studentmanagement.repository.StudentAcademicProgressionRepository;
import com.subrata.studentmanagement.repository.StudentEnrollmentRepository;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@Transactional(readOnly = true)
public class StudentAcademicProgressionServiceImpl
        implements StudentAcademicProgressionService {
    private final StudentAcademicProgressionRepository progressionRepository;
    private final StudentEnrollmentRepository enrollmentRepository;
    private final EntityManager entityManager;
    public StudentAcademicProgressionServiceImpl(
            StudentAcademicProgressionRepository progressionRepository,
            StudentEnrollmentRepository enrollmentRepository,
            EntityManager entityManager
    ) {
        this.progressionRepository = progressionRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.entityManager = entityManager;
    }
    @Override
    @Transactional
    public StudentAcademicProgressionResponseDTO recordProgression(
            StudentAcademicProgressionRequestDTO request
    ) {
        if (request == null) {
            throw new IllegalArgumentException("Progression request is required");
        }
        if (request.enrollmentId() == null) {
            throw new IllegalArgumentException("Enrollment ID is required");
        }
        if (request.result() == null) {
            throw new IllegalArgumentException("Progression result is required");
        }
        StudentEnrollment enrollment = enrollmentRepository
                .findByIdForUpdate(request.enrollmentId())
                .orElseThrow(() -> new StudentEnrollmentNotFoundException(
                        "Student enrollment not found with ID: "
                                + request.enrollmentId()
                ));
        validateCompletedEnrollment(enrollment);
        validateResultDate(request.resultDate(), enrollment.getEnrollmentDate());
        if (progressionRepository.existsByStudentEnrollmentId(
                enrollment.getId())) {
            throw new StudentAcademicProgressionAlreadyExistsException(
                    "A progression result already exists for enrollment ID: "
                            + enrollment.getId()
            );
        }
        StudentAcademicProgression progression =
                new StudentAcademicProgression();
        progression.setStudentEnrollment(enrollment);
        progression.setResult(request.result());
        progression.setResultDate(request.resultDate());
        progression.setRemarks(request.remarks());
        StudentAcademicProgression saved =
                progressionRepository.save(progression);
        entityManager.flush();
        entityManager.refresh(saved);
        return toResponseDTO(saved);
    }
    @Override
    public StudentAcademicProgressionResponseDTO getProgressionById(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Progression ID must be positive"
            );
        }
        StudentAcademicProgression progression = progressionRepository
                .findById(id)
                .orElseThrow(() -> new StudentAcademicProgressionNotFoundException(
                        "Progression record not found with ID: " + id
                ));
        return toResponseDTO(progression);
    }
    @Override
    public StudentAcademicProgressionResponseDTO getProgressionByEnrollmentId(
            Long enrollmentId
    ) {
        if (enrollmentId == null || enrollmentId <= 0) {
            throw new IllegalArgumentException(
                    "Enrollment ID must be positive"
            );
        }
        StudentAcademicProgression progression = progressionRepository
                .findByStudentEnrollmentId(enrollmentId)
                .orElseThrow(() -> new StudentAcademicProgressionNotFoundException(
                        "Progression record not found for enrollment ID: "
                                + enrollmentId
                ));
        return toResponseDTO(progression);
    }
    @Override
    public List<StudentAcademicProgressionResponseDTO>
    getStudentProgressionHistory(Long studentId) {
        if (studentId == null || studentId <= 0) {
            throw new IllegalArgumentException(
                    "Student ID must be positive"
            );
        }
        return progressionRepository
                .findAllByStudentEnrollmentStudentIdOrderByCreatedAtDesc(
                        studentId
                )
                .stream()
                .map(this::toResponseDTO)
                .toList();
    }
    @Override
    @Transactional
    public StudentAcademicProgressionResponseDTO updateProgression(
            Long id,
            StudentAcademicProgressionUpdateDTO request
    ) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Progression ID must be positive"
            );
        }
        if (request == null) {
            throw new IllegalArgumentException(
                    "Progression update request is required"
            );
        }
        if (request.result() == null) {
            throw new IllegalArgumentException(
                    "Progression result is required"
            );
        }
        StudentAcademicProgression progression = progressionRepository
                .findByIdForUpdate(id)
                .orElseThrow(() -> new StudentAcademicProgressionNotFoundException(
                        "Progression record not found with ID: " + id
                ));
        StudentEnrollment enrollment = enrollmentRepository
                .findByIdForUpdate(
                        progression.getStudentEnrollment().getId()
                )
                .orElseThrow(() -> new StudentEnrollmentNotFoundException(
                        "Student enrollment not found with ID: "
                                + progression.getStudentEnrollment().getId()
                ));
        validateCompletedEnrollment(enrollment);
        validateResultDate(request.resultDate(), enrollment.getEnrollmentDate());
        progression.setResult(request.result());
        progression.setResultDate(request.resultDate());
        progression.setRemarks(request.remarks());
        StudentAcademicProgression updated =
                progressionRepository.save(progression);
        entityManager.flush();
        entityManager.refresh(updated);
        return toResponseDTO(updated);
    }
    private void validateCompletedEnrollment(StudentEnrollment enrollment) {
        if (enrollment.getStatus() != StudentEnrollmentStatus.COMPLETED) {
            throw new StudentEnrollmentNotCompletedException(
                    "Progression can only be recorded for a completed enrollment. "
                            + "Current status: " + enrollment.getStatus()
            );
        }
    }
    private void validateResultDate(
            LocalDate resultDate,
            LocalDate enrollmentDate
    ) {
        if (resultDate != null && resultDate.isBefore(enrollmentDate)) {
            throw new IllegalArgumentException(
                    "Result date cannot be earlier than the enrollment date"
            );
        }
    }
    private StudentAcademicProgressionResponseDTO toResponseDTO(
            StudentAcademicProgression progression
    ) {
        StudentEnrollment enrollment = progression.getStudentEnrollment();
        Student student = enrollment.getStudent();
        AcademicGroup group = enrollment.getAcademicGroup();
        Department department = group.getDepartment();
        Semester semester = group.getSemester();
        return new StudentAcademicProgressionResponseDTO(
                progression.getId(),
                enrollment.getId(),
                student.getId(),
                student.getName(),
                student.getEmail(),
                group.getId(),
                department.getDepartmentCode(),
                department.getDepartmentName(),
                semester.getSemesterNumber(),
                semester.getSemesterName(),
                enrollment.getEnrollmentDate(),
                progression.getResult(),
                progression.getResultDate(),
                progression.getRemarks(),
                progression.getCreatedAt(),
                progression.getUpdatedAt()
        );
    }
}