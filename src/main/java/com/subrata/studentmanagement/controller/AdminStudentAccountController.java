package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.LinkStudentAccountRequest;
import com.subrata.studentmanagement.dto.StudentResponseDTO;
import com.subrata.studentmanagement.service.StudentAccountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
@RestController
@RequestMapping("/api/admin/student-accounts")
public class AdminStudentAccountController {
    private final StudentAccountService studentAccountService;
    public AdminStudentAccountController(
            StudentAccountService studentAccountService) {
        this.studentAccountService = studentAccountService;
    }
    @PostMapping("/link")
    public ResponseEntity<StudentResponseDTO> linkStudentAccount(
            @Valid @RequestBody LinkStudentAccountRequest request) {
        StudentResponseDTO linkedStudent =
                studentAccountService.linkStudentAccount(
                        request.getLoginId().trim(),
                        request.getStudentId()
                );
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(linkedStudent);
    }
}