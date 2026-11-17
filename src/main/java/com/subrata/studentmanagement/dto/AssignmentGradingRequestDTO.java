package com.subrata.studentmanagement.dto;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
public class AssignmentGradingRequestDTO {
    @NotNull(message = "Marks obtained are required")
    @DecimalMin(value = "0.00", message = "Marks obtained cannot be negative")
    private BigDecimal marksObtained;
    private String feedback;
    public BigDecimal getMarksObtained() { return marksObtained; }
    public void setMarksObtained(BigDecimal marksObtained) { this.marksObtained = marksObtained; }
    public String getFeedback() { return feedback; }
    public void setFeedback(String feedback) { this.feedback = feedback; }
}