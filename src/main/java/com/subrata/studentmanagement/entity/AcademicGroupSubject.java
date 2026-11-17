package com.subrata.studentmanagement.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity
@Table(
        name = "academic_group_subjects",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_group_subject",
                        columnNames = {
                                "academic_group_id",
                                "subject_id"
                        }
                )
        },
        indexes = {
                @Index(
                        name = "idx_group_subjects_subject",
                        columnList = "subject_id"
                ),
                @Index(
                        name = "idx_group_subjects_teacher",
                        columnList = "teacher_id"
                )
        }
)
public class AcademicGroupSubject {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "academic_group_id", nullable = false)
    private AcademicGroup academicGroup;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teacher_id", nullable = false)
    private Teacher teacher;
    @Column(nullable = false)
    private boolean active = true;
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
    public AcademicGroupSubject() {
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
    public Subject getSubject() {
        return subject;
    }
    public void setSubject(Subject subject) {
        this.subject = subject;
    }
    public Teacher getTeacher() {
        return teacher;
    }
    public void setTeacher(Teacher teacher) {
        this.teacher = teacher;
    }
    public boolean isActive() {
        return active;
    }
    public void setActive(boolean active) {
        this.active = active;
    }
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}