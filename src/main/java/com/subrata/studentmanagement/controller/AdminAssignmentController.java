package com.subrata.studentmanagement.controller;

import com.subrata.studentmanagement.dto.AssignmentRequestDTO;
import com.subrata.studentmanagement.dto.AssignmentResponseDTO;
import com.subrata.studentmanagement.dto.AssignmentStatusUpdateDTO;
import com.subrata.studentmanagement.dto.AssignmentSubmissionResponseDTO;
import com.subrata.studentmanagement.dto.AssignmentUpdateDTO;
import com.subrata.studentmanagement.service.AssignmentManagementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/admin/assignments")
public class AdminAssignmentController {
    private final AssignmentManagementService assignmentManagementService;
    public AdminAssignmentController(
            AssignmentManagementService assignmentManagementService) {
        this.assignmentManagementService = assignmentManagementService;
    }
    @PostMapping
    public ResponseEntity<AssignmentResponseDTO> createAssignment(
            @Valid @RequestBody AssignmentRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(assignmentManagementService.createAssignment(request));
    }
    @GetMapping
    public ResponseEntity<List<AssignmentResponseDTO>> getAssignments(
            @RequestParam(required = false) Long academicGroupId,
            @RequestParam(required = false) Long teacherId) {
        if (academicGroupId != null && teacherId != null) {
            return ResponseEntity.badRequest().build();
        }
        if (academicGroupId != null) {
            return ResponseEntity.ok(
                    assignmentManagementService.getAssignmentsByAcademicGroup(
                            academicGroupId));
        }
        if (teacherId != null) {
            return ResponseEntity.ok(
                    assignmentManagementService.getAssignmentsByTeacher(teacherId));
        }
        return ResponseEntity.ok(
                assignmentManagementService.getAllAssignments());
    }
    @GetMapping("/{assignmentId}")
    public ResponseEntity<AssignmentResponseDTO> getAssignment(
            @PathVariable Long assignmentId) {
        return ResponseEntity.ok(
                assignmentManagementService.getAssignmentById(assignmentId));
    }
    @PutMapping("/{assignmentId}")
    public ResponseEntity<AssignmentResponseDTO> updateAssignment(
            @PathVariable Long assignmentId,
            @Valid @RequestBody AssignmentUpdateDTO request) {
        return ResponseEntity.ok(
                assignmentManagementService.updateAssignment(assignmentId, request));
    }
    @PatchMapping("/{assignmentId}/status")
    public ResponseEntity<AssignmentResponseDTO> updateAssignmentStatus(
            @PathVariable Long assignmentId,
            @Valid @RequestBody AssignmentStatusUpdateDTO request) {
        return ResponseEntity.ok(
                assignmentManagementService.updateAssignmentStatus(
                        assignmentId, request));
    }
    @GetMapping("/{assignmentId}/submissions")
    public ResponseEntity<List<AssignmentSubmissionResponseDTO>> getSubmissions(
            @PathVariable Long assignmentId) {
        return ResponseEntity.ok(
                assignmentManagementService.getAssignmentSubmissions(assignmentId));
    }
    @GetMapping("/submissions/{submissionId}")
    public ResponseEntity<AssignmentSubmissionResponseDTO> getSubmission(
            @PathVariable Long submissionId) {
        return ResponseEntity.ok(
                assignmentManagementService.getSubmissionById(submissionId));
    }

}