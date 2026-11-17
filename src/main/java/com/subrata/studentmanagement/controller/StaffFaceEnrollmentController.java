package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.StaffFaceEnrollmentRequestDTO;
import com.subrata.studentmanagement.service.face.StaffFaceEnrollmentService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
@RestController
@RequestMapping({
        "/api/admin/face",
        "/api/teacher/face"
})
public class StaffFaceEnrollmentController {
    private final StaffFaceEnrollmentService enrollmentService;
    public StaffFaceEnrollmentController(
            StaffFaceEnrollmentService enrollmentService
    ) {
        this.enrollmentService = enrollmentService;
    }
    @PostMapping("/enrollment")
    public ResponseEntity<StaffFaceEnrollmentService.EnrollmentResult>
    enrollCurrentStaffFace(
            @Valid @RequestBody StaffFaceEnrollmentRequestDTO request,
            Authentication authentication
    ) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        StaffFaceEnrollmentService.EnrollmentResult result =
                enrollmentService.enrollCurrentStaffFace(
                        authentication.getName(),
                        request.imageBase64()
                );
        return ResponseEntity.status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(result);
    }
}