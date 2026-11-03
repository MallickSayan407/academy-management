package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.TeacherRequestDTO;
import com.subrata.studentmanagement.dto.TeacherResponseDTO;
import org.springframework.data.domain.Page;
public interface TeacherService {
    TeacherResponseDTO createTeacher(TeacherRequestDTO request);
    Page<TeacherResponseDTO> getAllTeachers(
            int page,
            int size,
            String sortBy,
            String direction
    );
    TeacherResponseDTO getTeacherById(Long id);
    TeacherResponseDTO updateTeacher(Long id, TeacherRequestDTO request);
    TeacherResponseDTO updateTeacherStatus(Long id, boolean active);
}