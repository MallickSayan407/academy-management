package com.subrata.studentmanagement.repository;
import com.subrata.studentmanagement.entity.Subject;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface SubjectRepository extends JpaRepository<Subject, Long> {
    Optional<Subject> findBySubjectCodeIgnoreCase(String subjectCode);
    boolean existsBySubjectCodeIgnoreCase(String subjectCode);
    boolean existsBySubjectCodeIgnoreCaseAndIdNot(
            String subjectCode,
            Long id
    );
    List<Subject> findAllByOrderBySubjectNameAsc();
    List<Subject> findByActiveTrueOrderBySubjectNameAsc();
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Subject s WHERE s.id = :id")
    Optional<Subject> findByIdForUpdate(@Param("id") Long id);
}