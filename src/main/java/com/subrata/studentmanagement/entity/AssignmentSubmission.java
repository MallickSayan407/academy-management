package com.subrata.studentmanagement.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity
@Table(
        name = "assignment_submissions",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_assignment_submission_enrollment",
                        columnNames = {
                                "assignment_id",
                                "student_enrollment_id"
                        }
                )
        },
        indexes = {
                @Index(
                        name = "idx_assignment_submissions_enrollment",
                        columnList = "student_enrollment_id"
                )
        }
)
public class AssignmentSubmission {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assignment_id", nullable = false)
    private Assignment assignment;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_enrollment_id", nullable = false)
    private StudentEnrollment studentEnrollment;
    @Column(
            name = "created_at",
            insertable = false,
            updatable = false
    )
    private LocalDateTime createdAt;
    public AssignmentSubmission() {
    }
    public Long getId() {
        return id;
    }
    public Assignment getAssignment() {
        return assignment;
    }
    public void setAssignment(Assignment assignment) {
        this.assignment = assignment;
    }
    public StudentEnrollment getStudentEnrollment() {
        return studentEnrollment;
    }
    public void setStudentEnrollment(StudentEnrollment studentEnrollment) {
        this.studentEnrollment = studentEnrollment;
    }
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}