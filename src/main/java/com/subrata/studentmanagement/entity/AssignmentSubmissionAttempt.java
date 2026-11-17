package com.subrata.studentmanagement.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
@Entity
@Table(
        name = "assignment_submission_attempts",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_assignment_attempt_number",
                        columnNames = {
                                "submission_id",
                                "attempt_number"
                        }
                )
        },
        indexes = {
                @Index(
                        name = "idx_assignment_attempts_submitted_at",
                        columnList = "submitted_at"
                ),
                @Index(
                        name = "idx_assignment_attempts_graded_by",
                        columnList = "graded_by_teacher_id"
                )
        }
)
public class AssignmentSubmissionAttempt {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submission_id", nullable = false)
    private AssignmentSubmission submission;
    @Column(name = "attempt_number", nullable = false)
    private Integer attemptNumber;
    @Column(name = "submitted_at", nullable = false)
    private LocalDateTime submittedAt;
    @Column(name = "submission_text", columnDefinition = "LONGTEXT")
    private String submissionText;
    @Column(name = "attachment_reference", length = 1000)
    private String attachmentReference;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AssignmentSubmissionAttemptStatus status;
    @Column(name = "submitted_late", nullable = false)
    private boolean submittedLate = false;
    @Column(name = "marks_obtained", precision = 7, scale = 2)
    private BigDecimal marksObtained;
    @Column(columnDefinition = "TEXT")
    private String feedback;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "graded_by_teacher_id")
    private Teacher gradedByTeacher;
    @Column(name = "graded_at")
    private LocalDateTime gradedAt;
    public AssignmentSubmissionAttempt() {
    }
    public Long getId() {
        return id;
    }
    public AssignmentSubmission getSubmission() {
        return submission;
    }
    public void setSubmission(AssignmentSubmission submission) {
        this.submission = submission;
    }
    public Integer getAttemptNumber() {
        return attemptNumber;
    }
    public void setAttemptNumber(Integer attemptNumber) {
        this.attemptNumber = attemptNumber;
    }
    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }
    public void setSubmittedAt(LocalDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }
    public String getSubmissionText() {
        return submissionText;
    }
    public void setSubmissionText(String submissionText) {
        this.submissionText = submissionText;
    }
    public String getAttachmentReference() {
        return attachmentReference;
    }
    public void setAttachmentReference(String attachmentReference) {
        this.attachmentReference = attachmentReference;
    }
    public AssignmentSubmissionAttemptStatus getStatus() {
        return status;
    }
    public void setStatus(AssignmentSubmissionAttemptStatus status) {
        this.status = status;
    }
    public boolean isSubmittedLate() {
        return submittedLate;
    }
    public void setSubmittedLate(boolean submittedLate) {
        this.submittedLate = submittedLate;
    }
    public BigDecimal getMarksObtained() {
        return marksObtained;
    }
    public void setMarksObtained(BigDecimal marksObtained) {
        this.marksObtained = marksObtained;
    }
    public String getFeedback() {
        return feedback;
    }
    public void setFeedback(String feedback) {
        this.feedback = feedback;
    }
    public Teacher getGradedByTeacher() {
        return gradedByTeacher;
    }
    public void setGradedByTeacher(Teacher gradedByTeacher) {
        this.gradedByTeacher = gradedByTeacher;
    }
    public LocalDateTime getGradedAt() {
        return gradedAt;
    }
    public void setGradedAt(LocalDateTime gradedAt) {
        this.gradedAt = gradedAt;
    }
}