package com.subrata.studentmanagement.entity;
import jakarta.persistence.*;
import java.time.LocalDate;
@Entity
@Table(
        name = "teachers",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_teacher_email",
                        columnNames = "email"
                )
        }
)
public class Teacher {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 100)
    private String name;
    @Column(nullable = false, unique = true, length = 150)
    private String email;
    @Column(length = 10)
    private String phone;
    @Column(nullable = false, length = 100)
    private String subject;
    @Column(length = 150)
    private String qualification;
    @Column(name = "joining_date")
    private LocalDate joiningDate;
    // Retained for compatibility with the existing teacher API.
    @Column(nullable = false, length = 100)
    private String department;
    // Maps the existing V3 teachers.department_id column.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department departmentRecord;
    @Column(nullable = false)
    private boolean active = true;
    public Teacher() {
    }
    public Long getId() {
        return id;
    }
    public void setId(Long id) {
        this.id = id;
    }
    public String getName() {
        return name;
    }
    public void setName(String name) {
        this.name = name;
    }
    public String getEmail() {
        return email;
    }
    public void setEmail(String email) {
        this.email = email;
    }
    public String getPhone() {
        return phone;
    }
    public void setPhone(String phone) {
        this.phone = phone;
    }
    public String getSubject() {
        return subject;
    }
    public void setSubject(String subject) {
        this.subject = subject;
    }
    public String getQualification() {
        return qualification;
    }
    public void setQualification(String qualification) {
        this.qualification = qualification;
    }
    public LocalDate getJoiningDate() {
        return joiningDate;
    }
    public void setJoiningDate(LocalDate joiningDate) {
        this.joiningDate = joiningDate;
    }
    public String getDepartment() {
        return department;
    }
    public void setDepartment(String department) {
        this.department = department;
    }
    public Department getDepartmentRecord() {
        return departmentRecord;
    }
    public void setDepartmentRecord(Department departmentRecord) {
        this.departmentRecord = departmentRecord;
    }
    public boolean isActive() {
        return active;
    }
    public void setActive(boolean active) {
        this.active = active;
    }
}