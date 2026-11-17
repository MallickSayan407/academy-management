package com.subrata.studentmanagement.dto;
import com.subrata.studentmanagement.entity.AssignmentSubmissionAttemptStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
public class AssignmentSubmissionAttemptResponseDTO {
    private Long id;
    private Long submissionId;
    private Integer attemptNumber;
    private LocalDateTime submittedAt;
    private String submissionText;
    private String attachmentReference;
    private AssignmentSubmissionAttemptStatus status;
    private boolean submittedLate;
    private BigDecimal marksObtained;
    private String feedback;
    private Long gradedByTeacherId;
    private LocalDateTime gradedAt;
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getSubmissionId() { return submissionId; }
    public void setSubmissionId(Long submissionId) { this.submissionId = submissionId; }
    public Integer getAttemptNumber() { return attemptNumber; }
    public void setAttemptNumber(Integer attemptNumber) { this.attemptNumber = attemptNumber; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }
    public String getSubmissionText() { return submissionText; }
    public void setSubmissionText(String submissionText) { this.submissionText = submissionText; }
    public String getAttachmentReference() { return attachmentReference; }
    public void setAttachmentReference(String attachmentReference) { this.attachmentReference = attachmentReference; }
    public AssignmentSubmissionAttemptStatus getStatus() { return status; }
    public void setStatus(AssignmentSubmissionAttemptStatus status) { this.status = status; }
    public boolean isSubmittedLate() { return submittedLate; }
    public void setSubmittedLate(boolean submittedLate) { this.submittedLate = submittedLate; }
    public BigDecimal getMarksObtained() { return marksObtained; }
    public void setMarksObtained(BigDecimal marksObtained) { this.marksObtained = marksObtained; }
    public String getFeedback() { return feedback; }
    public void setFeedback(String feedback) { this.feedback = feedback; }
    public Long getGradedByTeacherId() { return gradedByTeacherId; }
    public void setGradedByTeacherId(Long gradedByTeacherId) { this.gradedByTeacherId = gradedByTeacherId; }
    public LocalDateTime getGradedAt() { return gradedAt; }
    public void setGradedAt(LocalDateTime gradedAt) { this.gradedAt = gradedAt; }
}