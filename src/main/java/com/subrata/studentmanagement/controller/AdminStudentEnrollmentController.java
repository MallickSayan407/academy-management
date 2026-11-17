package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.StudentEnrollmentRequestDTO;
import com.subrata.studentmanagement.dto.StudentEnrollmentResponseDTO;
import com.subrata.studentmanagement.entity.StudentEnrollmentStatus;
import com.subrata.studentmanagement.service.StudentEnrollmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/admin/student-enrollments")
public class AdminStudentEnrollmentController {
    private final StudentEnrollmentService enrollmentService;
    public AdminStudentEnrollmentController(
            StudentEnrollmentService enrollmentService
    ) {
        this.enrollmentService = enrollmentService;
    }
    // ============================================================
    // CREATE STUDENT ENROLLMENT
    // ============================================================
    @PostMapping
    public ResponseEntity<StudentEnrollmentResponseDTO> createEnrollment(
            @Valid @RequestBody StudentEnrollmentRequestDTO request
    ) {
        StudentEnrollmentResponseDTO response =
                enrollmentService.createEnrollment(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
    // ============================================================
    // GET ENROLLMENT BY ID
    // ============================================================
    @GetMapping("/{id}")
    public ResponseEntity<StudentEnrollmentResponseDTO> getEnrollmentById(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                enrollmentService.getEnrollmentById(id)
        );
    }
    // ============================================================
    // GET STUDENT ENROLLMENT HISTORY
    // ============================================================
    @GetMapping("/student/{studentId}")
    public ResponseEntity<List<StudentEnrollmentResponseDTO>>
    getStudentEnrollmentHistory(
            @PathVariable Long studentId
    ) {
        return ResponseEntity.ok(
                enrollmentService.getStudentEnrollmentHistory(studentId)
        );
    }
    // ============================================================
    // GET ENROLLMENTS BY ACADEMIC GROUP
    // ============================================================
    @GetMapping("/academic-group/{groupId}")
    public ResponseEntity<List<StudentEnrollmentResponseDTO>>
    getGroupEnrollments(
            @PathVariable Long groupId
    ) {
        return ResponseEntity.ok(
                enrollmentService.getGroupEnrollments(groupId)
        );
    }
    // ============================================================
    // COMPLETE / WITHDRAW STUDENT ENROLLMENT
    // ============================================================
    @PatchMapping("/{id}/status")
    public ResponseEntity<StudentEnrollmentResponseDTO>
    updateEnrollmentStatus(
            @PathVariable Long id,
            @RequestParam StudentEnrollmentStatus status
    ) {
        return ResponseEntity.ok(
                enrollmentService.updateEnrollmentStatus(id, status)
        );
    }
}