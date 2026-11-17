package com.subrata.studentmanagement.repository;
import com.subrata.studentmanagement.entity.AcademicGroup;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
public interface AcademicGroupRepository
        extends JpaRepository<AcademicGroup, Long> {
    boolean existsByDepartmentIdAndSemesterId(
            Long departmentId,
            Long semesterId
    );
    Optional<AcademicGroup> findByDepartmentIdAndSemesterId(
            Long departmentId,
            Long semesterId
    );
    boolean existsByClassTeacherId(Long teacherId);
    boolean existsByClassTeacherIdAndActiveTrue(Long teacherId);
    Optional<AcademicGroup> findByClassTeacherId(Long teacherId);
    Page<AcademicGroup> findByDepartmentId(
            Long departmentId,
            Pageable pageable
    );
    Page<AcademicGroup> findBySemesterId(
            Long semesterId,
            Pageable pageable
    );
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT ag FROM AcademicGroup ag
            WHERE ag.id = :groupId
              AND ag.active = true
              AND ag.classTeacher.id = :teacherId
            """)
    Optional<AcademicGroup> findActiveAssignedGroupForUpdate(
            @Param("groupId") Long groupId,
            @Param("teacherId") Long teacherId
    );
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT ag FROM AcademicGroup ag WHERE ag.id = :id")
    Optional<AcademicGroup> findByIdForUpdate(@Param("id") Long id);
}