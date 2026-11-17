package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.StudentAcademicProgressionRequestDTO;
import com.subrata.studentmanagement.dto.StudentAcademicProgressionResponseDTO;
import com.subrata.studentmanagement.dto.StudentAcademicProgressionUpdateDTO;
import com.subrata.studentmanagement.service.StudentAcademicProgressionService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/admin/student-progressions")
public class AdminStudentAcademicProgressionController {
    private final StudentAcademicProgressionService progressionService;
    public AdminStudentAcademicProgressionController(
            StudentAcademicProgressionService progressionService
    ) {
        this.progressionService = progressionService;
    }
    // ============================================================
    // RECORD STUDENT ACADEMIC PROGRESSION
    // ============================================================
    @PostMapping
    public ResponseEntity<StudentAcademicProgressionResponseDTO>
    recordProgression(
            @Valid @RequestBody StudentAcademicProgressionRequestDTO request
    ) {
        StudentAcademicProgressionResponseDTO response =
                progressionService.recordProgression(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
    // ============================================================
    // GET PROGRESSION BY ID
    // ============================================================
    @GetMapping("/{id}")
    public ResponseEntity<StudentAcademicProgressionResponseDTO>
    getProgressionById(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                progressionService.getProgressionById(id)
        );
    }
    // ============================================================
    // GET PROGRESSION BY ENROLLMENT ID
    // ============================================================
    @GetMapping("/enrollment/{enrollmentId}")
    public ResponseEntity<StudentAcademicProgressionResponseDTO>
    getProgressionByEnrollmentId(
            @PathVariable Long enrollmentId
    ) {
        return ResponseEntity.ok(
                progressionService.getProgressionByEnrollmentId(enrollmentId)
        );
    }
    // ============================================================
    // GET STUDENT PROGRESSION HISTORY
    // ============================================================
    @GetMapping("/student/{studentId}")
    public ResponseEntity<List<StudentAcademicProgressionResponseDTO>>
    getStudentProgressionHistory(
            @PathVariable Long studentId
    ) {
        return ResponseEntity.ok(
                progressionService.getStudentProgressionHistory(studentId)
        );
    }
    // ============================================================
    // UPDATE / CORRECT PROGRESSION RESULT
    // ============================================================
    @PutMapping("/{id}")
    public ResponseEntity<StudentAcademicProgressionResponseDTO>
    updateProgression(
            @PathVariable Long id,
            @Valid @RequestBody StudentAcademicProgressionUpdateDTO request
    ) {
        return ResponseEntity.ok(
                progressionService.updateProgression(id, request)
        );
    }
}