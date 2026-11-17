package com.subrata.studentmanagement.repository;
import com.subrata.studentmanagement.entity.StaffFaceProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface StaffFaceProfileRepository
        extends JpaRepository<StaffFaceProfile, Long> {
    Optional<StaffFaceProfile> findByUserAccount_Id(Long userAccountId);
    boolean existsByUserAccount_Id(Long userAccountId);
}