package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.AcademicGroupSubjectRequestDTO;
import com.subrata.studentmanagement.dto.AcademicGroupSubjectResponseDTO;
import com.subrata.studentmanagement.dto.SubjectRequestDTO;
import com.subrata.studentmanagement.dto.SubjectResponseDTO;
import java.util.List;
public interface SubjectManagementService {
    SubjectResponseDTO createSubject(SubjectRequestDTO request);
    List<SubjectResponseDTO> getAllSubjects();
    List<SubjectResponseDTO> getActiveSubjects();
    SubjectResponseDTO getSubjectById(Long id);
    SubjectResponseDTO updateSubject(
            Long id,
            SubjectRequestDTO request
    );
    SubjectResponseDTO updateSubjectStatus(
            Long id,
            boolean active
    );
    AcademicGroupSubjectResponseDTO assignSubjectToAcademicGroup(
            AcademicGroupSubjectRequestDTO request
    );
    List<AcademicGroupSubjectResponseDTO> getAcademicGroupSubjects(
            Long academicGroupId
    );
    List<AcademicGroupSubjectResponseDTO> getActiveAcademicGroupSubjects(
            Long academicGroupId
    );
    List<AcademicGroupSubjectResponseDTO> getTeacherSubjectAssignments(
            Long teacherId
    );
    AcademicGroupSubjectResponseDTO updateAcademicGroupSubjectStatus(
            Long offeringId,
            boolean active
    );
}