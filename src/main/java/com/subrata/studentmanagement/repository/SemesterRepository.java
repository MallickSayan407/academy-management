package com.subrata.studentmanagement.repository;
import com.subrata.studentmanagement.entity.Semester;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
public interface SemesterRepository extends JpaRepository<Semester, Long> {
    boolean existsByAcademicSessionIdAndSemesterNumber(
            Long academicSessionId,
            Integer semesterNumber
    );
    List<Semester> findAllByAcademicSessionId(Long academicSessionId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT s FROM Semester s
            WHERE s.academicSession.id = :sessionId
            AND s.active = true
            """)
    Optional<Semester> findActiveSemesterForUpdate(
            @Param("sessionId") Long sessionId
    );
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Semester s WHERE s.id = :id")
    Optional<Semester> findByIdForUpdate(@Param("id") Long id);
}