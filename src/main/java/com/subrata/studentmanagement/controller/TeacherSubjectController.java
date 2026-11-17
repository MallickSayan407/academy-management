package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.AcademicGroupSubjectResponseDTO;
import com.subrata.studentmanagement.dto.TeacherResponseDTO;
import com.subrata.studentmanagement.service.SubjectManagementService;
import com.subrata.studentmanagement.service.TeacherAccountService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
@RestController
@RequestMapping("/api/teacher/subjects")
public class TeacherSubjectController {
    private final TeacherAccountService teacherAccountService;
    private final SubjectManagementService subjectManagementService;
    public TeacherSubjectController(
            TeacherAccountService teacherAccountService,
            SubjectManagementService subjectManagementService) {
        this.teacherAccountService = teacherAccountService;
        this.subjectManagementService = subjectManagementService;
    }
    @GetMapping
    public ResponseEntity<List<AcademicGroupSubjectResponseDTO>> getMySubjects(
            Authentication authentication) {
        TeacherResponseDTO teacher =
                teacherAccountService.getCurrentTeacherProfile(authentication.getName());
        List<AcademicGroupSubjectResponseDTO> subjects =
                subjectManagementService.getTeacherSubjectAssignments(teacher.id());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(subjects);
    }
}