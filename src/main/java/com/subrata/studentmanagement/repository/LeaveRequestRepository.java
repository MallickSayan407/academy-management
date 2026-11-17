package com.subrata.studentmanagement.repository;
import com.subrata.studentmanagement.entity.LeaveRequest;
import com.subrata.studentmanagement.entity.LeaveRequestStatus;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface LeaveRequestRepository
        extends JpaRepository<LeaveRequest, Long> {
    boolean existsByStudentEnrollment_IdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            Long enrollmentId,
            Collection<LeaveRequestStatus> statuses,
            LocalDate requestedEndDate,
            LocalDate requestedStartDate
    );
    List<LeaveRequest>
    findAllByStudentEnrollment_Student_IdOrderByCreatedAtDesc(Long studentId);
    List<LeaveRequest>
    findAllByStudentEnrollment_IdOrderByCreatedAtDesc(Long enrollmentId);
    Optional<LeaveRequest> findByIdAndStudentEnrollment_Student_Id(
            Long id,
            Long studentId
    );
    List<LeaveRequest>
    findAllByStudentEnrollment_AcademicGroup_IdOrderByCreatedAtDesc(
            Long academicGroupId
    );
    Optional<LeaveRequest>
    findByIdAndStudentEnrollment_AcademicGroup_Id(
            Long id,
            Long academicGroupId
    );
    List<LeaveRequest> findAllByOrderByCreatedAtDesc();
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT leaveRequest
            FROM LeaveRequest leaveRequest
            WHERE leaveRequest.id = :id
            """)
    Optional<LeaveRequest> findByIdForUpdate(
            @Param("id") Long id
    );
}
