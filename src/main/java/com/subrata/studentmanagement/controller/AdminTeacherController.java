package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.TeacherRequestDTO;
import com.subrata.studentmanagement.dto.TeacherResponseDTO;
import com.subrata.studentmanagement.service.TeacherService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/admin/teachers")
public class AdminTeacherController {
    private final TeacherService teacherService;
    public AdminTeacherController(TeacherService teacherService) {
        this.teacherService = teacherService;
    }
    // ============================================================
    // CREATE TEACHER
    // ============================================================
    @PostMapping
    public ResponseEntity<TeacherResponseDTO> createTeacher(
            @Valid @RequestBody TeacherRequestDTO request
    ) {
        TeacherResponseDTO response =
                teacherService.createTeacher(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
    // ============================================================
    // GET ALL TEACHERS - PAGINATION + SORTING
    // ============================================================
    @GetMapping
    public ResponseEntity<Page<TeacherResponseDTO>> getAllTeachers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String direction
    ) {
        Page<TeacherResponseDTO> response =
                teacherService.getAllTeachers(
                        page,
                        size,
                        sortBy,
                        direction
                );
        return ResponseEntity.ok(response);
    }
    // ============================================================
    // GET TEACHER BY ID
    // ============================================================
    @GetMapping("/{id}")
    public ResponseEntity<TeacherResponseDTO> getTeacherById(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                teacherService.getTeacherById(id)
        );
    }
    // ============================================================
    // UPDATE TEACHER
    // ============================================================
    @PutMapping("/{id}")
    public ResponseEntity<TeacherResponseDTO> updateTeacher(
            @PathVariable Long id,
            @Valid @RequestBody TeacherRequestDTO request
    ) {
        return ResponseEntity.ok(
                teacherService.updateTeacher(id, request)
        );
    }
    // ============================================================
    // ACTIVATE / DEACTIVATE TEACHER
    // ============================================================
    @PatchMapping("/{id}/status")
    public ResponseEntity<TeacherResponseDTO> updateTeacherStatus(
            @PathVariable Long id,
            @RequestParam boolean active
    ) {
        return ResponseEntity.ok(
                teacherService.updateTeacherStatus(id, active)
        );
    }
}