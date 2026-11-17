package com.subrata.studentmanagement.entity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
@Entity
@Table(name = "academic_activation_lock")
public class AcademicActivationLock {
    @Id
    @Column(name = "id", nullable = false)
    private Byte id;
    protected AcademicActivationLock() {
    }
    public Byte getId() {
        return id;
    }
}