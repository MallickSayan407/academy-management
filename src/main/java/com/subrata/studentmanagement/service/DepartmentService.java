package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.DepartmentRequestDTO;
import com.subrata.studentmanagement.dto.DepartmentResponseDTO;
import org.springframework.data.domain.Page;
import java.util.List;
public interface DepartmentService {
    DepartmentResponseDTO createDepartment(
            DepartmentRequestDTO request
    );
    Page<DepartmentResponseDTO> getAllDepartments(
            int page,
            int size,
            String sortBy,
            String direction
    );
    DepartmentResponseDTO getDepartmentById(Long id);
    DepartmentResponseDTO updateDepartment(
            Long id,
            DepartmentRequestDTO request
    );
    DepartmentResponseDTO updateDepartmentStatus(
            Long id,
            boolean active
    );
    List<DepartmentResponseDTO> getActiveDepartments();
}
