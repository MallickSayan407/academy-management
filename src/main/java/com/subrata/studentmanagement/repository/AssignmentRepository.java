package com.subrata.studentmanagement.repository;
import com.subrata.studentmanagement.entity.Assignment;
import com.subrata.studentmanagement.entity.AssignmentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
    List<Assignment> findAllByAcademicGroup_IdOrderByDueAtAsc(Long academicGroupId);
    List<Assignment> findAllByAcademicGroup_IdAndStatusOrderByDueAtAsc(
            Long academicGroupId, AssignmentStatus status);
    List<Assignment> findAllByAcademicGroupSubject_IdOrderByDueAtAsc(
            Long academicGroupSubjectId);
    List<Assignment> findAllByTeacher_IdOrderByDueAtDesc(Long teacherId);
    boolean existsByAcademicGroup_Id(Long academicGroupId);
    Optional<Assignment> findByIdAndTeacher_Id(Long id, Long teacherId);
    boolean existsByAcademicGroupSubject_IdAndStatus(
            Long academicGroupSubjectId, AssignmentStatus status);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Assignment a WHERE a.id = :id")
    Optional<Assignment> findByIdForUpdate(@Param("id") Long id);
}