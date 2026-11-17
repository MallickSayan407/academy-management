package com.subrata.studentmanagement.entity;
import jakarta.persistence.*;
import java.time.LocalDate;
@Entity
@Table(
        name = "semesters",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_semester_session_number",
                        columnNames = {"academic_session_id", "semester_number"}
                )
        }
)
public class Semester {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "academic_session_id", nullable = false)
    private AcademicSession academicSession;
    @Column(name = "semester_number", nullable = false)
    private Integer semesterNumber;
    @Column(name = "semester_name", nullable = false, length = 50)
    private String semesterName;
    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;
    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;
    @Column(name = "active", nullable = false)
    private boolean active = false;
    public Semester() {
    }
    public Long getId() {
        return id;
    }
    public void setId(Long id) {
        this.id = id;
    }
    public AcademicSession getAcademicSession() {
        return academicSession;
    }
    public void setAcademicSession(AcademicSession academicSession) {
        this.academicSession = academicSession;
    }
    public Integer getSemesterNumber() {
        return semesterNumber;
    }
    public void setSemesterNumber(Integer semesterNumber) {
        this.semesterNumber = semesterNumber;
    }
    public String getSemesterName() {
        return semesterName;
    }
    public void setSemesterName(String semesterName) {
        this.semesterName = semesterName;
    }
    public LocalDate getStartDate() {
        return startDate;
    }
    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }
    public LocalDate getEndDate() {
        return endDate;
    }
    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }
    public boolean isActive() {
        return active;
    }
    public void setActive(boolean active) {
        this.active = active;
    }
}