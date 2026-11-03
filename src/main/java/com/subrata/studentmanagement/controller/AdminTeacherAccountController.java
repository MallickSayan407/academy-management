package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.LinkTeacherAccountRequest;
import com.subrata.studentmanagement.dto.TeacherResponseDTO;
import com.subrata.studentmanagement.service.TeacherAccountService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
@RestController
@RequestMapping("/api/admin/teacher-accounts")
public class AdminTeacherAccountController {
    private final TeacherAccountService teacherAccountService;
    public AdminTeacherAccountController(
            TeacherAccountService teacherAccountService
    ) {
        this.teacherAccountService = teacherAccountService;
    }
    // ============================================================
    // LINK TEACHER ACCOUNT
    // ============================================================
    @PostMapping("/link")
    public ResponseEntity<TeacherResponseDTO> linkTeacherAccount(
            @Valid @RequestBody LinkTeacherAccountRequest request
    ) {
        TeacherResponseDTO response =
                teacherAccountService.linkTeacherAccount(
                        request.getLoginId(),
                        request.getTeacherId()
                );
        return ResponseEntity.ok(response);
    }
}