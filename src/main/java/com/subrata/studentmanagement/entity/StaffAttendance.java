package com.subrata.studentmanagement.entity;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
@Entity
@Table(
        name = "staff_attendance",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_staff_attendance_user_date",
                        columnNames = {"user_account_id", "attendance_date"}
                )
        },
        indexes = {
                @Index(
                        name = "idx_staff_attendance_date",
                        columnList = "attendance_date"
                )
        }
)
public class StaffAttendance {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_account_id", nullable = false)
    private UserAccount userAccount;
    @Column(name = "attendance_date", nullable = false)
    private LocalDate attendanceDate;
    @Column(name = "check_in_at", nullable = false)
    private LocalDateTime checkInAt;
    @Column(name = "check_out_at")
    private LocalDateTime checkOutAt;
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    public StaffAttendance() {
    }
    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
    public Long getId() {
        return id;
    }
    public UserAccount getUserAccount() {
        return userAccount;
    }
    public void setUserAccount(UserAccount userAccount) {
        this.userAccount = userAccount;
    }
    public LocalDate getAttendanceDate() {
        return attendanceDate;
    }
    public void setAttendanceDate(LocalDate attendanceDate) {
        this.attendanceDate = attendanceDate;
    }
    public LocalDateTime getCheckInAt() {
        return checkInAt;
    }
    public void setCheckInAt(LocalDateTime checkInAt) {
        this.checkInAt = checkInAt;
    }
    public LocalDateTime getCheckOutAt() {
        return checkOutAt;
    }
    public void setCheckOutAt(LocalDateTime checkOutAt) {
        this.checkOutAt = checkOutAt;
    }
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}