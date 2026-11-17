package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.DepartmentRequestDTO;
import com.subrata.studentmanagement.dto.DepartmentResponseDTO;
import com.subrata.studentmanagement.service.DepartmentService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/admin/departments")
public class AdminDepartmentController {
    private final DepartmentService departmentService;
    public AdminDepartmentController(
            DepartmentService departmentService
    ) {
        this.departmentService = departmentService;
    }
    // ============================================================
    // CREATE DEPARTMENT
    // ============================================================
    @PostMapping
    public ResponseEntity<DepartmentResponseDTO> createDepartment(
            @Valid @RequestBody DepartmentRequestDTO request
    ) {
        DepartmentResponseDTO response =
                departmentService.createDepartment(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
    // ============================================================
    // GET ALL DEPARTMENTS - PAGINATION + SORTING
    // ============================================================
    @GetMapping
    public ResponseEntity<Page<DepartmentResponseDTO>> getAllDepartments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String direction
    ) {
        Page<DepartmentResponseDTO> response =
                departmentService.getAllDepartments(
                        page,
                        size,
                        sortBy,
                        direction
                );
        return ResponseEntity.ok(response);
    }
    // ============================================================
    // GET ACTIVE DEPARTMENTS
    // ============================================================
    @GetMapping("/active")
    public ResponseEntity<List<DepartmentResponseDTO>>
    getActiveDepartments() {
        return ResponseEntity.ok(
                departmentService.getActiveDepartments()
        );
    }
    // ============================================================
    // GET DEPARTMENT BY ID
    // ============================================================
    @GetMapping("/{id}")
    public ResponseEntity<DepartmentResponseDTO> getDepartmentById(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                departmentService.getDepartmentById(id)
        );
    }
    // ============================================================
    // UPDATE DEPARTMENT
    // ============================================================
    @PutMapping("/{id}")
    public ResponseEntity<DepartmentResponseDTO> updateDepartment(
            @PathVariable Long id,
            @Valid @RequestBody DepartmentRequestDTO request
    ) {
        return ResponseEntity.ok(
                departmentService.updateDepartment(id, request)
        );
    }
    // ============================================================
    // ACTIVATE / DEACTIVATE DEPARTMENT
    // ============================================================
    @PatchMapping("/{id}/status")
    public ResponseEntity<DepartmentResponseDTO> updateDepartmentStatus(
            @PathVariable Long id,
            @RequestParam boolean active
    ) {
        return ResponseEntity.ok(
                departmentService.updateDepartmentStatus(id, active)
        );
    }
}