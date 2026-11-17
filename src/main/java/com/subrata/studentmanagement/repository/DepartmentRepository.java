package com.subrata.studentmanagement.repository;
import com.subrata.studentmanagement.entity.Department;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface DepartmentRepository
        extends JpaRepository<Department, Long> {
    Optional<Department> findByDepartmentCodeIgnoreCase(
            String departmentCode
    );
    boolean existsByDepartmentCodeIgnoreCase(
            String departmentCode
    );
    Page<Department> findByActive(
            boolean active,
            Pageable pageable
    );
    List<Department> findByActiveTrue();
}
