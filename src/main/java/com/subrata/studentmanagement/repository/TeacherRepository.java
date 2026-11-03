package com.subrata.studentmanagement.repository;
import com.subrata.studentmanagement.entity.Teacher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface TeacherRepository extends JpaRepository<Teacher, Long> {
    Optional<Teacher> findByEmail(String email);
    List<Teacher> findByNameContainingIgnoreCase(String name);
    List<Teacher> findByDepartmentIgnoreCase(String department);
    List<Teacher> findBySubjectIgnoreCase(String subject);
    Page<Teacher> findByActive(boolean active, Pageable pageable);
    List<Teacher> findByActiveTrue();
    boolean existsByEmail(String email);
}