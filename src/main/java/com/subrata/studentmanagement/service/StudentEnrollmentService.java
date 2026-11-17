package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.StudentEnrollmentRequestDTO;
import com.subrata.studentmanagement.dto.StudentEnrollmentResponseDTO;
import com.subrata.studentmanagement.entity.StudentEnrollmentStatus;
import java.util.List;
public interface StudentEnrollmentService {
    StudentEnrollmentResponseDTO createEnrollment(
            StudentEnrollmentRequestDTO request
    );
    StudentEnrollmentResponseDTO getEnrollmentById(Long enrollmentId);
    List<StudentEnrollmentResponseDTO> getStudentEnrollmentHistory(
            Long studentId
    );
    List<StudentEnrollmentResponseDTO> getGroupEnrollments(
            Long academicGroupId
    );
    StudentEnrollmentResponseDTO updateEnrollmentStatus(
            Long enrollmentId,
            StudentEnrollmentStatus status
    );
}