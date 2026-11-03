package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.TeacherResponseDTO;
import com.subrata.studentmanagement.service.TeacherAccountService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
@RestController
@RequestMapping("/api/teacher")
public class TeacherProfileController {
    private final TeacherAccountService teacherAccountService;
    public TeacherProfileController(
            TeacherAccountService teacherAccountService
    ) {
        this.teacherAccountService = teacherAccountService;
    }
    // ============================================================
    // GET CURRENT TEACHER PROFILE
    // ============================================================
    @GetMapping("/me")
    public ResponseEntity<TeacherResponseDTO> getCurrentTeacherProfile(
            Authentication authentication
    ) {
        TeacherResponseDTO response =
                teacherAccountService.getCurrentTeacherProfile(
                        authentication.getName()
                );
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }
}