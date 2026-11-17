package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.AcademicGroupRequestDTO;
import com.subrata.studentmanagement.dto.AcademicGroupResponseDTO;
import com.subrata.studentmanagement.dto.ClassTeacherAssignmentRequestDTO;
import com.subrata.studentmanagement.service.AcademicGroupService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/admin/academic-groups")
public class AdminAcademicGroupController {
    private final AcademicGroupService academicGroupService;
    public AdminAcademicGroupController(
            AcademicGroupService academicGroupService
    ) {
        this.academicGroupService = academicGroupService;
    }
    // ============================================================
    // CREATE ACADEMIC GROUP
    // ============================================================
    @PostMapping
    public ResponseEntity<AcademicGroupResponseDTO> createAcademicGroup(
            @Valid @RequestBody AcademicGroupRequestDTO request
    ) {
        AcademicGroupResponseDTO response =
                academicGroupService.createAcademicGroup(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
    // ============================================================
    // GET ALL ACADEMIC GROUPS - PAGINATION + SORTING
    // ============================================================
    @GetMapping
    public ResponseEntity<Page<AcademicGroupResponseDTO>>
    getAllAcademicGroups(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String direction
    ) {
        return ResponseEntity.ok(
                academicGroupService.getAllAcademicGroups(
                        page,
                        size,
                        sortBy,
                        direction
                )
        );
    }
    // ============================================================
    // GET ACADEMIC GROUP BY ID
    // ============================================================
    @GetMapping("/{id}")
    public ResponseEntity<AcademicGroupResponseDTO> getAcademicGroupById(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                academicGroupService.getAcademicGroupById(id)
        );
    }
    // ============================================================
    // UPDATE ACADEMIC GROUP
    // ============================================================
    @PutMapping("/{id}")
    public ResponseEntity<AcademicGroupResponseDTO> updateAcademicGroup(
            @PathVariable Long id,
            @Valid @RequestBody AcademicGroupRequestDTO request
    ) {
        return ResponseEntity.ok(
                academicGroupService.updateAcademicGroup(id, request)
        );
    }
    // ============================================================
    // ASSIGN / UNASSIGN CLASS TEACHER
    // ============================================================
    @PatchMapping("/{id}/class-teacher")
    public ResponseEntity<AcademicGroupResponseDTO> assignClassTeacher(
            @PathVariable Long id,
            @Valid @RequestBody ClassTeacherAssignmentRequestDTO request
    ) {
        return ResponseEntity.ok(
                academicGroupService.assignClassTeacher(
                        id,
                        request.teacherId()
                )
        );
    }
    // ============================================================
    // ACTIVATE / DEACTIVATE ACADEMIC GROUP
    // ============================================================
    @PatchMapping("/{id}/status")
    public ResponseEntity<AcademicGroupResponseDTO> updateAcademicGroupStatus(
            @PathVariable Long id,
            @RequestParam boolean active
    ) {
        return ResponseEntity.ok(
                academicGroupService.updateAcademicGroupStatus(id, active)
        );
    }
    // ============================================================
    // GET GROUPS BY DEPARTMENT
    // ============================================================
    @GetMapping("/department/{departmentId}")
    public ResponseEntity<Page<AcademicGroupResponseDTO>>
    getAcademicGroupsByDepartment(
            @PathVariable Long departmentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String direction
    ) {
        return ResponseEntity.ok(
                academicGroupService.getAcademicGroupsByDepartment(
                        departmentId,
                        page,
                        size,
                        sortBy,
                        direction
                )
        );
    }
    // ============================================================
    // GET GROUPS BY SEMESTER
    // ============================================================
    @GetMapping("/semester/{semesterId}")
    public ResponseEntity<Page<AcademicGroupResponseDTO>>
    getAcademicGroupsBySemester(
            @PathVariable Long semesterId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String direction
    ) {
        return ResponseEntity.ok(
                academicGroupService.getAcademicGroupsBySemester(
                        semesterId,
                        page,
                        size,
                        sortBy,
                        direction
                )
        );
    }
}