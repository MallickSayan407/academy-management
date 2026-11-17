package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.AcademicGroupSubjectRequestDTO;
import com.subrata.studentmanagement.dto.AcademicGroupSubjectResponseDTO;
import com.subrata.studentmanagement.service.SubjectManagementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/admin/academic-group-subjects")
public class AdminAcademicGroupSubjectController {
    private final SubjectManagementService subjectManagementService;
    public AdminAcademicGroupSubjectController(
            SubjectManagementService subjectManagementService) {
        this.subjectManagementService = subjectManagementService;
    }
    @PostMapping
    public ResponseEntity<AcademicGroupSubjectResponseDTO> assignSubjectToAcademicGroup(
            @Valid @RequestBody AcademicGroupSubjectRequestDTO request) {
        AcademicGroupSubjectResponseDTO response =
                subjectManagementService.assignSubjectToAcademicGroup(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    @GetMapping("/academic-group/{groupId}")
    public ResponseEntity<List<AcademicGroupSubjectResponseDTO>> getAcademicGroupSubjects(
            @PathVariable Long groupId) {
        return ResponseEntity.ok(
                subjectManagementService.getAcademicGroupSubjects(groupId));
    }
    @GetMapping("/academic-group/{groupId}/active")
    public ResponseEntity<List<AcademicGroupSubjectResponseDTO>> getActiveAcademicGroupSubjects(
            @PathVariable Long groupId) {
        return ResponseEntity.ok(
                subjectManagementService.getActiveAcademicGroupSubjects(groupId));
    }
    @PatchMapping("/{offeringId}/status")
    public ResponseEntity<AcademicGroupSubjectResponseDTO> updateAcademicGroupSubjectStatus(
            @PathVariable Long offeringId,
            @RequestParam boolean active) {
        return ResponseEntity.ok(
                subjectManagementService.updateAcademicGroupSubjectStatus(offeringId, active));
    }
}