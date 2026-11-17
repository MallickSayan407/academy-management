package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.AssignmentResponseDTO;
import com.subrata.studentmanagement.dto.AssignmentSubmissionRequestDTO;
import com.subrata.studentmanagement.dto.AssignmentSubmissionResponseDTO;
import com.subrata.studentmanagement.service.AssignmentManagementService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/student/assignments")
public class StudentAssignmentController {
    private final AssignmentManagementService assignmentManagementService;
    public StudentAssignmentController(
            AssignmentManagementService assignmentManagementService) {
        this.assignmentManagementService = assignmentManagementService;
    }
    @GetMapping
    public ResponseEntity<List<AssignmentResponseDTO>> getMyAssignments(
            Authentication authentication) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(assignmentManagementService.getCurrentStudentAssignments(
                        authentication.getName()));
    }
    @PostMapping("/{assignmentId}/submissions")
    public ResponseEntity<AssignmentSubmissionResponseDTO> submitAssignment(
            @PathVariable Long assignmentId,
            @Valid @RequestBody AssignmentSubmissionRequestDTO request,
            Authentication authentication) {
        AssignmentSubmissionResponseDTO response =
                assignmentManagementService.submitAssignment(
                        authentication.getName(), assignmentId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(response);
    }
    @GetMapping("/{assignmentId}/submissions/me")
    public ResponseEntity<AssignmentSubmissionResponseDTO> getMySubmission(
            @PathVariable Long assignmentId,
            Authentication authentication) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(assignmentManagementService.getCurrentStudentSubmission(
                        authentication.getName(), assignmentId));
    }
}