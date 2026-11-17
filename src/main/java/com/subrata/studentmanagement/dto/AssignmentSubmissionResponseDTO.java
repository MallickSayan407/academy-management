package com.subrata.studentmanagement.dto;
import java.time.LocalDateTime;
import java.util.List;
public class AssignmentSubmissionResponseDTO {
    private Long id;
    private Long assignmentId;
    private Long studentEnrollmentId;
    private LocalDateTime createdAt;
    private List<AssignmentSubmissionAttemptResponseDTO> attempts;
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getAssignmentId() { return assignmentId; }
    public void setAssignmentId(Long assignmentId) { this.assignmentId = assignmentId; }
    public Long getStudentEnrollmentId() { return studentEnrollmentId; }
    public void setStudentEnrollmentId(Long studentEnrollmentId) { this.studentEnrollmentId = studentEnrollmentId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public List<AssignmentSubmissionAttemptResponseDTO> getAttempts() { return attempts; }
    public void setAttempts(List<AssignmentSubmissionAttemptResponseDTO> attempts) { this.attempts = attempts; }
}