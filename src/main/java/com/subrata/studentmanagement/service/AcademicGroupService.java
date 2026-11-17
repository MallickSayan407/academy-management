package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.AcademicGroupRequestDTO;
import com.subrata.studentmanagement.dto.AcademicGroupResponseDTO;
import org.springframework.data.domain.Page;
public interface AcademicGroupService {
    AcademicGroupResponseDTO createAcademicGroup(
            AcademicGroupRequestDTO request
    );
    Page<AcademicGroupResponseDTO> getAllAcademicGroups(
            int page,
            int size,
            String sortBy,
            String direction
    );
    AcademicGroupResponseDTO getAcademicGroupById(Long id);
    AcademicGroupResponseDTO updateAcademicGroup(
            Long id,
            AcademicGroupRequestDTO request
    );
    AcademicGroupResponseDTO assignClassTeacher(
            Long academicGroupId,
            Long teacherId
    );
    AcademicGroupResponseDTO updateAcademicGroupStatus(
            Long id,
            boolean active
    );
    Page<AcademicGroupResponseDTO> getAcademicGroupsByDepartment(
            Long departmentId,
            int page,
            int size,
            String sortBy,
            String direction
    );
    Page<AcademicGroupResponseDTO> getAcademicGroupsBySemester(
            Long semesterId,
            int page,
            int size,
            String sortBy,
            String direction
    );
}