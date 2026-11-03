package com.subrata.studentmanagement.entity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
@Entity
@Table(
        name = "user_accounts",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_user_account_student",
                        columnNames = "student_id"
                ),
                @UniqueConstraint(
                        name = "uk_user_account_teacher",
                        columnNames = "teacher_id"
                )
        }
)
public class UserAccount {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(
            name = "login_id",
            nullable = false,
            unique = true,
            length = 50
    )
    private String loginId;
    @JsonIgnore
    @Column(
            name = "password_hash",
            nullable = false,
            length = 100
    )
    private String passwordHash;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;
    @Column(nullable = false)
    private boolean enabled = true;
    @Column(
            name = "password_change_required",
            nullable = false
    )
    private boolean passwordChangeRequired = false;
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "student_id",
            unique = true
    )
    @JsonIgnore
    private Student student;
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "teacher_id",
            unique = true
    )
    @JsonIgnore
    private Teacher teacher;
    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private LocalDateTime createdAt;
    @Column(
            name = "updated_at",
            nullable = false
    )
    private LocalDateTime updatedAt;
    public UserAccount() {
    }
    public UserAccount(
            String loginId,
            String passwordHash,
            Role role
    ) {
        this.loginId = loginId;
        this.passwordHash = passwordHash;
        this.role = role;
        this.enabled = true;
        this.passwordChangeRequired = false;
    }
    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
    public Long getId() {
        return id;
    }
    public String getLoginId() {
        return loginId;
    }
    public void setLoginId(String loginId) {
        this.loginId = loginId;
    }
    @JsonIgnore
    public String getPasswordHash() {
        return passwordHash;
    }
    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }
    public Role getRole() {
        return role;
    }
    public void setRole(Role role) {
        this.role = role;
    }
    public boolean isEnabled() {
        return enabled;
    }
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
    public boolean isPasswordChangeRequired() {
        return passwordChangeRequired;
    }
    public void setPasswordChangeRequired(boolean passwordChangeRequired) {
        this.passwordChangeRequired = passwordChangeRequired;
    }
    @JsonIgnore
    public Student getStudent() {
        return student;
    }
    public void setStudent(Student student) {
        this.student = student;
    }
    @JsonIgnore
    public Teacher getTeacher() {
        return teacher;
    }
    public void setTeacher(Teacher teacher) {
        this.teacher = teacher;
    }
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}