package com.subrata.studentmanagement.entity;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
@Entity
@Table(name = "student_academic_progressions")
public class StudentAcademicProgression {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "student_enrollment_id",
            nullable = false
    )
    private StudentEnrollment studentEnrollment;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AcademicProgressionResult result;
    @Column(name = "result_date")
    private LocalDate resultDate;
    @Column(length = 1000)
    private String remarks;
    @Column(
            name = "created_at",
            insertable = false,
            updatable = false
    )
    private LocalDateTime createdAt;
    @Column(
            name = "updated_at",
            insertable = false,
            updatable = false
    )
    private LocalDateTime updatedAt;
    public StudentAcademicProgression() {
    }
    public Long getId() {
        return id;
    }
    public StudentEnrollment getStudentEnrollment() {
        return studentEnrollment;
    }
    public void setStudentEnrollment(
            StudentEnrollment studentEnrollment
    ) {
        this.studentEnrollment = studentEnrollment;
    }
    public AcademicProgressionResult getResult() {
        return result;
    }
    public void setResult(AcademicProgressionResult result) {
        this.result = result;
    }
    public LocalDate getResultDate() {
        return resultDate;
    }
    public void setResultDate(LocalDate resultDate) {
        this.resultDate = resultDate;
    }
    public String getRemarks() {
        return remarks;
    }
    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}