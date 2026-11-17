package com.subrata.studentmanagement.entity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
@Entity
@Table(
        name = "academic_groups",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_academic_group_department_semester",
                        columnNames = {"department_id", "semester_id"}
                ),
                @UniqueConstraint(
                        name = "uk_academic_group_class_teacher",
                        columnNames = {"class_teacher_id"}
                )
        }
)
public class AcademicGroup {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "semester_id", nullable = false)
    private Semester semester;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "class_teacher_id")
    private Teacher classTeacher;
    @Column(nullable = false)
    private boolean active = true;
    public AcademicGroup() {
    }
    public Long getId() {
        return id;
    }
    public Department getDepartment() {
        return department;
    }
    public void setDepartment(Department department) {
        this.department = department;
    }
    public Semester getSemester() {
        return semester;
    }
    public void setSemester(Semester semester) {
        this.semester = semester;
    }
    public Teacher getClassTeacher() {
        return classTeacher;
    }
    public void setClassTeacher(Teacher classTeacher) {
        this.classTeacher = classTeacher;
    }
    public boolean isActive() {
        return active;
    }
    public void setActive(boolean active) {
        this.active = active;
    }
}