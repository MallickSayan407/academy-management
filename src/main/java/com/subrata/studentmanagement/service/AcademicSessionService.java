package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.AcademicSessionRequestDTO;
import com.subrata.studentmanagement.dto.AcademicSessionResponseDTO;
import org.springframework.data.domain.Page;
import java.util.Optional;
public interface AcademicSessionService {
    AcademicSessionResponseDTO createAcademicSession(
            AcademicSessionRequestDTO request
    );
    Page<AcademicSessionResponseDTO> getAllAcademicSessions(
            int page,
            int size,
            String sortBy,
            String direction
    );
    AcademicSessionResponseDTO getAcademicSessionById(Long id);
    AcademicSessionResponseDTO updateAcademicSession(
            Long id,
            AcademicSessionRequestDTO request
    );
    AcademicSessionResponseDTO updateAcademicSessionStatus(
            Long id,
            boolean active
    );
    Optional<AcademicSessionResponseDTO> getActiveAcademicSession();
}