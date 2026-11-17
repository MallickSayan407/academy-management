package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.AcademicGroupSubjectResponseDTO;
import com.subrata.studentmanagement.dto.StudentResponseDTO;
import com.subrata.studentmanagement.entity.StudentEnrollment;
import com.subrata.studentmanagement.entity.StudentEnrollmentStatus;
import com.subrata.studentmanagement.exception.StudentEnrollmentNotFoundException;
import com.subrata.studentmanagement.repository.StudentEnrollmentRepository;
import com.subrata.studentmanagement.service.StudentAccountService;
import com.subrata.studentmanagement.service.SubjectManagementService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
@RestController
@RequestMapping("/api/student/subjects")
public class StudentSubjectController {
    private final StudentAccountService studentAccountService;
    private final StudentEnrollmentRepository studentEnrollmentRepository;
    private final SubjectManagementService subjectManagementService;
    public StudentSubjectController(
            StudentAccountService studentAccountService,
            StudentEnrollmentRepository studentEnrollmentRepository,
            SubjectManagementService subjectManagementService) {
        this.studentAccountService = studentAccountService;
        this.studentEnrollmentRepository = studentEnrollmentRepository;
        this.subjectManagementService = subjectManagementService;
    }
    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<List<AcademicGroupSubjectResponseDTO>> getMySubjects(
            Authentication authentication) {
        StudentResponseDTO student =
                studentAccountService.getCurrentStudentProfile(authentication.getName());
        StudentEnrollment enrollment = studentEnrollmentRepository
                .findByStudentIdAndStatus(
                        student.getId(),
                        StudentEnrollmentStatus.ACTIVE
                )
                .orElseThrow(() -> new StudentEnrollmentNotFoundException(
                        "No active enrollment found for the authenticated student"
                ));
        List<AcademicGroupSubjectResponseDTO> subjects =
                subjectManagementService.getActiveAcademicGroupSubjects(
                        enrollment.getAcademicGroup().getId()
                );
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(subjects);
    }
}