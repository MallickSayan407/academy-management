package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.StudentAcademicProgressionRequestDTO;
import com.subrata.studentmanagement.dto.StudentAcademicProgressionResponseDTO;
import com.subrata.studentmanagement.dto.StudentAcademicProgressionUpdateDTO;
import java.util.List;
public interface StudentAcademicProgressionService {
    StudentAcademicProgressionResponseDTO recordProgression(
            StudentAcademicProgressionRequestDTO request
    );
    StudentAcademicProgressionResponseDTO getProgressionById(
            Long id
    );
    StudentAcademicProgressionResponseDTO getProgressionByEnrollmentId(
            Long enrollmentId
    );
    List<StudentAcademicProgressionResponseDTO>
    getStudentProgressionHistory(Long studentId);
    StudentAcademicProgressionResponseDTO updateProgression(
            Long id,
            StudentAcademicProgressionUpdateDTO request
    );
}