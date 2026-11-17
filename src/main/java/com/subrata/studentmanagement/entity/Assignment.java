package com.subrata.studentmanagement.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
@Entity
@Table(
        name = "assignments",
        indexes = {
                @Index(
                        name = "idx_assignments_group_status",
                        columnList = "academic_group_id,status"
                ),
                @Index(
                        name = "idx_assignments_teacher_id",
                        columnList = "teacher_id"
                ),
                @Index(
                        name = "idx_assignments_due_at",
                        columnList = "due_at"
                ),
                @Index(
                        name = "idx_assignments_group_subject",
                        columnList = "academic_group_subject_id"
                )
        }
)
public class Assignment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "academic_group_id", nullable = false)
    private AcademicGroup academicGroup;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teacher_id", nullable = false)
    private Teacher teacher;
    // Nullable only for compatibility with assignments created before V12.
    // New application-created assignments must provide this relationship.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "academic_group_subject_id")
    private AcademicGroupSubject academicGroupSubject;
    @Column(nullable = false, length = 200)
    private String title;
    @Column(columnDefinition = "TEXT")
    private String description;
    @Column(name = "due_at", nullable = false)
    private LocalDateTime dueAt;
    @Column(name = "max_marks", nullable = false, precision = 7, scale = 2)
    private BigDecimal maxMarks;
    @Column(name = "max_attempts", nullable = false)
    private Integer maxAttempts = 3;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AssignmentStatus status = AssignmentStatus.DRAFT;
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
    public Assignment() {
    }
    public Long getId() {
        return id;
    }
    public AcademicGroup getAcademicGroup() {
        return academicGroup;
    }
    public void setAcademicGroup(AcademicGroup academicGroup) {
        this.academicGroup = academicGroup;
    }
    public Teacher getTeacher() {
        return teacher;
    }
    public void setTeacher(Teacher teacher) {
        this.teacher = teacher;
    }
    public AcademicGroupSubject getAcademicGroupSubject() {
        return academicGroupSubject;
    }
    public void setAcademicGroupSubject(
            AcademicGroupSubject academicGroupSubject
    ) {
        this.academicGroupSubject = academicGroupSubject;
    }
    public String getTitle() {
        return title;
    }
    public void setTitle(String title) {
        this.title = title;
    }
    public String getDescription() {
        return description;
    }
    public void setDescription(String description) {
        this.description = description;
    }
    public LocalDateTime getDueAt() {
        return dueAt;
    }
    public void setDueAt(LocalDateTime dueAt) {
        this.dueAt = dueAt;
    }
    public BigDecimal getMaxMarks() {
        return maxMarks;
    }
    public void setMaxMarks(BigDecimal maxMarks) {
        this.maxMarks = maxMarks;
    }
    public Integer getMaxAttempts() {
        return maxAttempts;
    }
    public void setMaxAttempts(Integer maxAttempts) {
        this.maxAttempts = maxAttempts;
    }
    public AssignmentStatus getStatus() {
        return status;
    }
    public void setStatus(AssignmentStatus status) {
        this.status = status;
    }
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}