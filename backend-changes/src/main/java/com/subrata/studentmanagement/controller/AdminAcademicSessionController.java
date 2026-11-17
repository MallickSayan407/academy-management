package com.subrata.studentmanagement.controller;

import com.subrata.studentmanagement.dto.AcademicSessionRequestDTO;
import com.subrata.studentmanagement.dto.AcademicSessionResponseDTO;
import com.subrata.studentmanagement.service.AcademicSessionService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/academic-sessions")
public class AdminAcademicSessionController {

    private final AcademicSessionService academicSessionService;

    public AdminAcademicSessionController(
            AcademicSessionService academicSessionService
    ) {
        this.academicSessionService = academicSessionService;
    }

    @PostMapping
    public ResponseEntity<AcademicSessionResponseDTO> createAcademicSession(
            @Valid @RequestBody AcademicSessionRequestDTO request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(academicSessionService.createAcademicSession(request));
    }

    @GetMapping
    public ResponseEntity<Page<AcademicSessionResponseDTO>> getAllAcademicSessions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "desc") String direction
    ) {
        return ResponseEntity.ok(
                academicSessionService.getAllAcademicSessions(
                        page, size, sortBy, direction));
    }

    // Returns 204 when no session is currently active.
    @GetMapping("/active")
    public ResponseEntity<AcademicSessionResponseDTO> getActiveAcademicSession() {
        return academicSessionService.getActiveAcademicSession()
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/{id}")
    public ResponseEntity<AcademicSessionResponseDTO> getAcademicSessionById(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                academicSessionService.getAcademicSessionById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<AcademicSessionResponseDTO> updateAcademicSession(
            @PathVariable Long id,
            @Valid @RequestBody AcademicSessionRequestDTO request
    ) {
        return ResponseEntity.ok(
                academicSessionService.updateAcademicSession(id, request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<AcademicSessionResponseDTO> updateAcademicSessionStatus(
            @PathVariable Long id,
            @RequestParam boolean active
    ) {
        return ResponseEntity.ok(
                academicSessionService.updateAcademicSessionStatus(id, active));
    }
}
