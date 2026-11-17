package com.subrata.studentmanagement.repository;
import com.subrata.studentmanagement.entity.StudentEnrollment;
import com.subrata.studentmanagement.entity.StudentEnrollmentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
public interface StudentEnrollmentRepository
        extends JpaRepository<StudentEnrollment, Long> {
    Optional<StudentEnrollment> findByStudentIdAndStatus(
            Long studentId,
            StudentEnrollmentStatus status
    );
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT enrollment
            FROM StudentEnrollment enrollment
            WHERE enrollment.student.id = :studentId
              AND enrollment.status = :status
            """)
    Optional<StudentEnrollment> findByStudentIdAndStatusForUpdate(
            @Param("studentId") Long studentId,
            @Param("status") StudentEnrollmentStatus status
    );
    boolean existsByAcademicGroup_Id(Long academicGroupId);
    boolean existsByStudentIdAndStatus(
            Long studentId,
            StudentEnrollmentStatus status
    );
    List<StudentEnrollment> findAllByStudentIdOrderByEnrollmentDateDesc(
            Long studentId
    );
    List<StudentEnrollment> findAllByAcademicGroupIdOrderByEnrollmentDateDesc(
            Long academicGroupId
    );
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT enrollment
            FROM StudentEnrollment enrollment
            WHERE enrollment.id = :id
            """)
    Optional<StudentEnrollment> findByIdForUpdate(
            @Param("id") Long id
    );
}
