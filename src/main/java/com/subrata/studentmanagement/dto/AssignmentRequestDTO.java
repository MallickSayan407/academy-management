package com.subrata.studentmanagement.dto;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
public class AssignmentRequestDTO {
    @NotNull(message = "Academic group subject ID is required")
    private Long academicGroupSubjectId;
    @NotBlank(message = "Assignment title is required")
    @Size(max = 200, message = "Title cannot exceed 200 characters")
    private String title;
    private String description;
    @NotNull(message = "Due date and time are required")
    private LocalDateTime dueAt;
    @NotNull(message = "Maximum marks are required")
    @DecimalMin(value = "0.01", message = "Maximum marks must be greater than zero")
    private BigDecimal maxMarks;
    @Min(value = 1, message = "Maximum attempts must be at least 1")
    private Integer maxAttempts = 3;
    public Long getAcademicGroupSubjectId() { return academicGroupSubjectId; }
    public void setAcademicGroupSubjectId(Long academicGroupSubjectId) { this.academicGroupSubjectId = academicGroupSubjectId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDateTime getDueAt() { return dueAt; }
    public void setDueAt(LocalDateTime dueAt) { this.dueAt = dueAt; }
    public BigDecimal getMaxMarks() { return maxMarks; }
    public void setMaxMarks(BigDecimal maxMarks) { this.maxMarks = maxMarks; }
    public Integer getMaxAttempts() { return maxAttempts; }
    public void setMaxAttempts(Integer maxAttempts) { this.maxAttempts = maxAttempts; }
}