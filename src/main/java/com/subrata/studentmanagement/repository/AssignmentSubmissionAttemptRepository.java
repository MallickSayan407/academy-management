package com.subrata.studentmanagement.repository;
import com.subrata.studentmanagement.entity.AssignmentSubmissionAttempt;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
public interface AssignmentSubmissionAttemptRepository
        extends JpaRepository<AssignmentSubmissionAttempt, Long> {
    List<AssignmentSubmissionAttempt> findAllBySubmission_IdOrderByAttemptNumberAsc(
            Long submissionId);
    Optional<AssignmentSubmissionAttempt>
    findTopBySubmission_IdOrderByAttemptNumberDesc(Long submissionId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM AssignmentSubmissionAttempt a WHERE a.id = :id")
    Optional<AssignmentSubmissionAttempt> findByIdForUpdate(@Param("id") Long id);
}