package com.subrata.studentmanagement.dto;
import jakarta.validation.constraints.Size;
public class AssignmentSubmissionRequestDTO {
    private String submissionText;
    @Size(max = 1000, message = "Attachment reference cannot exceed 1000 characters")
    private String attachmentReference;
    public String getSubmissionText() { return submissionText; }
    public void setSubmissionText(String submissionText) { this.submissionText = submissionText; }
    public String getAttachmentReference() { return attachmentReference; }
    public void setAttachmentReference(String attachmentReference) { this.attachmentReference = attachmentReference; }
}