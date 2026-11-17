package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.SemesterRequestDTO;
import com.subrata.studentmanagement.dto.SemesterResponseDTO;
import org.springframework.data.domain.Page;
import java.util.List;
public interface SemesterService {
    SemesterResponseDTO createSemester(
            SemesterRequestDTO request
    );
    Page<SemesterResponseDTO> getAllSemesters(
            int page,
            int size,
            String sortBy,
            String direction
    );
    SemesterResponseDTO getSemesterById(Long id);
    SemesterResponseDTO updateSemester(
            Long id,
            SemesterRequestDTO request
    );
    SemesterResponseDTO updateSemesterStatus(
            Long id,
            boolean active
    );
    List<SemesterResponseDTO> getSemestersByAcademicSession(
            Long academicSessionId
    );
    List<SemesterResponseDTO> getActiveSemestersByAcademicSession(
            Long academicSessionId
    );
}