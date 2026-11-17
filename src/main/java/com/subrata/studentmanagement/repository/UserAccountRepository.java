package com.subrata.studentmanagement.repository;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;
public interface UserAccountRepository
        extends JpaRepository<UserAccount, Long> {
    Optional<UserAccount> findByLoginId(String loginId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT account
            FROM UserAccount account
            WHERE account.id = :userAccountId
            """)
    Optional<UserAccount> findByIdForUpdate(
            @Param("userAccountId") Long userAccountId
    );
    boolean existsByLoginId(String loginId);
    Optional<UserAccount> findByStudent_Id(Long studentId);
    boolean existsByStudent_Id(Long studentId);
    Optional<UserAccount> findByTeacher_Id(Long teacherId);
    boolean existsByTeacher_Id(Long teacherId);
    Optional<UserAccount> findByLoginIdAndRole(
            String loginId,
            Role role
    );
}