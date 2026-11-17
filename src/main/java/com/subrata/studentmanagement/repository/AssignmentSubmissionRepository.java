package com.subrata.studentmanagement.repository;
import com.subrata.studentmanagement.entity.AssignmentSubmission;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
public interface AssignmentSubmissionRepository
        extends JpaRepository<AssignmentSubmission, Long> {
    Optional<AssignmentSubmission> findByAssignment_IdAndStudentEnrollment_Id(
            Long assignmentId, Long studentEnrollmentId);
    List<AssignmentSubmission> findAllByAssignment_IdOrderByCreatedAtAsc(
            Long assignmentId);
    List<AssignmentSubmission> findAllByStudentEnrollment_IdOrderByCreatedAtDesc(
            Long studentEnrollmentId);
    boolean existsByAssignment_Id(Long assignmentId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM AssignmentSubmission s WHERE s.id = :id")
    Optional<AssignmentSubmission> findByIdForUpdate(@Param("id") Long id);
}