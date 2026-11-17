package com.subrata.studentmanagement.controller;

import com.subrata.studentmanagement.dto.SemesterRequestDTO;
import com.subrata.studentmanagement.dto.SemesterResponseDTO;
import com.subrata.studentmanagement.service.SemesterService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/semesters")
public class AdminSemesterController {

    private final SemesterService semesterService;

    public AdminSemesterController(SemesterService semesterService) {
        this.semesterService = semesterService;
    }

    @PostMapping
    public ResponseEntity<SemesterResponseDTO> createSemester(
            @Valid @RequestBody SemesterRequestDTO request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(semesterService.createSemester(request));
    }

    @GetMapping
    public ResponseEntity<Page<SemesterResponseDTO>> getAllSemesters(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "desc") String direction
    ) {
        return ResponseEntity.ok(
                semesterService.getAllSemesters(page, size, sortBy, direction));
    }

    @GetMapping("/academic-session/{academicSessionId}")
    public ResponseEntity<List<SemesterResponseDTO>> getSemestersBySession(
            @PathVariable Long academicSessionId
    ) {
        return ResponseEntity.ok(
                semesterService.getSemestersByAcademicSession(academicSessionId));
    }

    @GetMapping("/academic-session/{academicSessionId}/active")
    public ResponseEntity<List<SemesterResponseDTO>> getActiveSemestersBySession(
            @PathVariable Long academicSessionId
    ) {
        return ResponseEntity.ok(
                semesterService.getActiveSemestersByAcademicSession(
                        academicSessionId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SemesterResponseDTO> getSemesterById(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(semesterService.getSemesterById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SemesterResponseDTO> updateSemester(
            @PathVariable Long id,
            @Valid @RequestBody SemesterRequestDTO request
    ) {
        return ResponseEntity.ok(semesterService.updateSemester(id, request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<SemesterResponseDTO> updateSemesterStatus(
            @PathVariable Long id,
            @RequestParam boolean active
    ) {
        return ResponseEntity.ok(
                semesterService.updateSemesterStatus(id, active));
    }
}
