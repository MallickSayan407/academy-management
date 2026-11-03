package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.StudentResponseDTO;
import com.subrata.studentmanagement.service.StudentAccountService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
@RestController
@RequestMapping("/api/student")
public class StudentProfileController {
    private final StudentAccountService studentAccountService;
    public StudentProfileController(
            StudentAccountService studentAccountService) {
        this.studentAccountService = studentAccountService;
    }
    @GetMapping("/me")
    public ResponseEntity<StudentResponseDTO> getMyProfile(
            Authentication authentication) {
        StudentResponseDTO profile =
                studentAccountService.getCurrentStudentProfile(
                        authentication.getName()
                );
        return ResponseEntity.ok(profile);
    }
}
