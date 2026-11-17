package com.subrata.studentmanagement.repository;
import com.subrata.studentmanagement.entity.Teacher;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
public interface TeacherRepository extends JpaRepository<Teacher, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM Teacher t WHERE t.id = :id")
    Optional<Teacher> findByIdForUpdate(@Param("id") Long id);
    Optional<Teacher> findByEmail(String email);
    List<Teacher> findByNameContainingIgnoreCase(String name);
    List<Teacher> findByDepartmentIgnoreCase(String department);
    List<Teacher> findByDepartmentRecord_Id(Long departmentId);
    List<Teacher> findByDepartmentRecord_IdAndActiveTrue(Long departmentId);
    List<Teacher> findBySubjectIgnoreCase(String subject);
    Page<Teacher> findByActive(boolean active, Pageable pageable);
    List<Teacher> findByActiveTrue();
    boolean existsByEmail(String email);
}