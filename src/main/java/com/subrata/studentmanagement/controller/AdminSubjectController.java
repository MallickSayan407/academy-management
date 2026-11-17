package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.SubjectRequestDTO;
import com.subrata.studentmanagement.dto.SubjectResponseDTO;
import com.subrata.studentmanagement.service.SubjectManagementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/admin/subjects")
public class AdminSubjectController {
    private final SubjectManagementService subjectManagementService;
    public AdminSubjectController(SubjectManagementService subjectManagementService) {
        this.subjectManagementService = subjectManagementService;
    }
    @PostMapping
    public ResponseEntity<SubjectResponseDTO> createSubject(
            @Valid @RequestBody SubjectRequestDTO request) {
        SubjectResponseDTO response = subjectManagementService.createSubject(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    @GetMapping
    public ResponseEntity<List<SubjectResponseDTO>> getAllSubjects() {
        return ResponseEntity.ok(subjectManagementService.getAllSubjects());
    }
    @GetMapping("/active")
    public ResponseEntity<List<SubjectResponseDTO>> getActiveSubjects() {
        return ResponseEntity.ok(subjectManagementService.getActiveSubjects());
    }
    @GetMapping("/{id}")
    public ResponseEntity<SubjectResponseDTO> getSubjectById(@PathVariable Long id) {
        return ResponseEntity.ok(subjectManagementService.getSubjectById(id));
    }
    @PutMapping("/{id}")
    public ResponseEntity<SubjectResponseDTO> updateSubject(
            @PathVariable Long id,
            @Valid @RequestBody SubjectRequestDTO request) {
        return ResponseEntity.ok(subjectManagementService.updateSubject(id, request));
    }
    @PatchMapping("/{id}/status")
    public ResponseEntity<SubjectResponseDTO> updateSubjectStatus(
            @PathVariable Long id,
            @RequestParam boolean active) {
        return ResponseEntity.ok(subjectManagementService.updateSubjectStatus(id, active));
    }
}