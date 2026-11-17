package com.subrata.studentmanagement.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity
@Table(
        name = "staff_face_profiles",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_staff_face_profile_user",
                        columnNames = "user_account_id"
                )
        }
)
public class StaffFaceProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_account_id", nullable = false)
    private UserAccount userAccount;
    @Column(
            name = "encrypted_embedding",
            nullable = false,
            columnDefinition = "BLOB"
    )
    private byte[] encryptedEmbedding;
    @Column(nullable = false)
    private boolean active = true;
    @Column(name = "enrolled_at", nullable = false)
    private LocalDateTime enrolledAt;
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    public StaffFaceProfile() {
    }
    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
        if (enrolledAt == null) {
            enrolledAt = now;
        }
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
    public byte[] getEncryptedEmbedding() {
        return encryptedEmbedding == null
                ? null
                : encryptedEmbedding.clone();
    }
    public void setEncryptedEmbedding(byte[] encryptedEmbedding) {
        this.encryptedEmbedding = encryptedEmbedding == null
                ? null
                : encryptedEmbedding.clone();
    }
    public boolean isActive() {
        return active;
    }
    public void setActive(boolean active) {
        this.active = active;
    }
    public LocalDateTime getEnrolledAt() {
        return enrolledAt;
    }
    public void setEnrolledAt(LocalDateTime enrolledAt) {
        this.enrolledAt = enrolledAt;
    }
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}