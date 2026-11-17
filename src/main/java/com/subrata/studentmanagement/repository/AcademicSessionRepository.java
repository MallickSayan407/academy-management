package com.subrata.studentmanagement.repository;
import com.subrata.studentmanagement.entity.AcademicSession;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
public interface AcademicSessionRepository
        extends JpaRepository<AcademicSession, Long> {
    Optional<AcademicSession> findBySessionNameIgnoreCase(String sessionName);
    boolean existsBySessionNameIgnoreCase(String sessionName);
    Optional<AcademicSession> findByActiveTrue();
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM AcademicSession s WHERE s.id = :id")
    Optional<AcademicSession> findByIdForUpdate(@Param("id") Long id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM AcademicSession s WHERE s.active = true")
    Optional<AcademicSession> findActiveSessionForUpdate();
}