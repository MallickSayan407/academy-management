package com.subrata.studentmanagement.controller;

import com.subrata.studentmanagement.dto.AcademicGroupResponseDTO;
import com.subrata.studentmanagement.dto.StudentEnrollmentResponseDTO;
import com.subrata.studentmanagement.service.TeacherAcademicGroupService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/teacher/academic-group")
public class TeacherAcademicGroupController {

    private final TeacherAcademicGroupService service;

    public TeacherAcademicGroupController(TeacherAcademicGroupService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<AcademicGroupResponseDTO> getMyGroup(
            Authentication authentication
    ) {
        return ResponseEntity.ok(service.getAssignedGroup(authentication.getName()));
    }

    @GetMapping("/students")
    public ResponseEntity<List<StudentEnrollmentResponseDTO>> getMyGroupStudents(
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                service.getAssignedGroupStudents(authentication.getName()));
    }
}
