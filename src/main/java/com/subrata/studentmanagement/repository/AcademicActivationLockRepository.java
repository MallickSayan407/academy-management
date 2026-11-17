package com.subrata.studentmanagement.repository;
import com.subrata.studentmanagement.entity.AcademicActivationLock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
public interface AcademicActivationLockRepository
        extends JpaRepository<AcademicActivationLock, Byte> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT lockRecord
            FROM AcademicActivationLock lockRecord
            WHERE lockRecord.id = :id
            """)
    Optional<AcademicActivationLock> findByIdForUpdate(
            @Param("id") Byte id
    );
}