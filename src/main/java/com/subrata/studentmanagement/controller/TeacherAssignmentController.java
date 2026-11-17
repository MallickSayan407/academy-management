package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.AssignmentGradingRequestDTO;
import com.subrata.studentmanagement.dto.AssignmentRequestDTO;
import com.subrata.studentmanagement.dto.AssignmentResponseDTO;
import com.subrata.studentmanagement.dto.AssignmentStatusUpdateDTO;
import com.subrata.studentmanagement.dto.AssignmentSubmissionResponseDTO;
import com.subrata.studentmanagement.dto.AssignmentUpdateDTO;
import com.subrata.studentmanagement.service.AssignmentManagementService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/teacher/assignments")
public class TeacherAssignmentController {
    private final AssignmentManagementService assignmentManagementService;
    public TeacherAssignmentController(
            AssignmentManagementService assignmentManagementService) {
        this.assignmentManagementService = assignmentManagementService;
    }
    @PostMapping
    public ResponseEntity<AssignmentResponseDTO> createAssignment(
            @Valid @RequestBody AssignmentRequestDTO request,
            Authentication authentication) {
        AssignmentResponseDTO response =
                assignmentManagementService.createTeacherAssignment(
                        authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(response);
    }
    @GetMapping
    public ResponseEntity<List<AssignmentResponseDTO>> getMyAssignments(
            Authentication authentication) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(assignmentManagementService.getCurrentTeacherAssignments(
                        authentication.getName()));
    }
    @PutMapping("/{assignmentId}")
    public ResponseEntity<AssignmentResponseDTO> updateAssignment(
            @PathVariable Long assignmentId,
            @Valid @RequestBody AssignmentUpdateDTO request,
            Authentication authentication) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(assignmentManagementService.updateTeacherAssignment(
                        authentication.getName(), assignmentId, request));
    }
    @PatchMapping("/{assignmentId}/status")
    public ResponseEntity<AssignmentResponseDTO> updateAssignmentStatus(
            @PathVariable Long assignmentId,
            @Valid @RequestBody AssignmentStatusUpdateDTO request,
            Authentication authentication) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(assignmentManagementService.updateTeacherAssignmentStatus(
                        authentication.getName(), assignmentId, request));
    }
    @GetMapping("/{assignmentId}/submissions")
    public ResponseEntity<List<AssignmentSubmissionResponseDTO>> getSubmissions(
            @PathVariable Long assignmentId,
            Authentication authentication) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(assignmentManagementService
                        .getCurrentTeacherAssignmentSubmissions(
                                authentication.getName(), assignmentId));
    }
    @PatchMapping("/attempts/{attemptId}/grade")
    public ResponseEntity<AssignmentSubmissionResponseDTO> gradeAttempt(
            @PathVariable Long attemptId,
            @Valid @RequestBody AssignmentGradingRequestDTO request,
            Authentication authentication) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(assignmentManagementService.gradeTeacherSubmissionAttempt(
                        authentication.getName(), attemptId, request));
    }
}