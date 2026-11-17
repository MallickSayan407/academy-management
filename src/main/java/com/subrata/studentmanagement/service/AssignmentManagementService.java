package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.AssignmentGradingRequestDTO;
import com.subrata.studentmanagement.dto.AssignmentRequestDTO;
import com.subrata.studentmanagement.dto.AssignmentResponseDTO;
import com.subrata.studentmanagement.dto.AssignmentStatusUpdateDTO;
import com.subrata.studentmanagement.dto.AssignmentSubmissionRequestDTO;
import com.subrata.studentmanagement.dto.AssignmentSubmissionResponseDTO;
import com.subrata.studentmanagement.dto.AssignmentUpdateDTO;
import java.util.List;
public interface AssignmentManagementService {
    AssignmentResponseDTO createAssignment(
            AssignmentRequestDTO request
    );
    AssignmentResponseDTO createTeacherAssignment(
            String loginId,
            AssignmentRequestDTO request
    );
    List<AssignmentResponseDTO> getAllAssignments();
    List<AssignmentResponseDTO> getAssignmentsByAcademicGroup(
            Long academicGroupId
    );
    List<AssignmentResponseDTO> getAssignmentsByTeacher(
            Long teacherId
    );
    List<AssignmentResponseDTO> getCurrentTeacherAssignments(
            String loginId
    );
    List<AssignmentResponseDTO> getCurrentStudentAssignments(
            String loginId
    );
    AssignmentResponseDTO getAssignmentById(Long assignmentId);
    AssignmentResponseDTO updateAssignment(
            Long assignmentId,
            AssignmentUpdateDTO request
    );
    AssignmentResponseDTO updateTeacherAssignment(
            String loginId,
            Long assignmentId,
            AssignmentUpdateDTO request
    );
    AssignmentResponseDTO updateAssignmentStatus(
            Long assignmentId,
            AssignmentStatusUpdateDTO request
    );
    AssignmentResponseDTO updateTeacherAssignmentStatus(
            String loginId,
            Long assignmentId,
            AssignmentStatusUpdateDTO request
    );
    AssignmentSubmissionResponseDTO submitAssignment(
            String loginId,
            Long assignmentId,
            AssignmentSubmissionRequestDTO request
    );
    AssignmentSubmissionResponseDTO getSubmissionById(
            Long submissionId
    );
    AssignmentSubmissionResponseDTO getCurrentStudentSubmission(
            String loginId,
            Long assignmentId
    );
    List<AssignmentSubmissionResponseDTO> getAssignmentSubmissions(
            Long assignmentId
    );
    List<AssignmentSubmissionResponseDTO> getCurrentTeacherAssignmentSubmissions(
            String loginId,
            Long assignmentId
    );

    AssignmentSubmissionResponseDTO gradeTeacherSubmissionAttempt(
            String loginId,
            Long attemptId,
            AssignmentGradingRequestDTO request
    );
}