package com.subrata.studentmanagement.repository;
import com.subrata.studentmanagement.entity.AcademicGroupSubject;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface AcademicGroupSubjectRepository
        extends JpaRepository<AcademicGroupSubject, Long> {
    boolean existsByAcademicGroup_Id(Long academicGroupId);
    boolean existsBySubject_IdAndActiveTrue(Long subjectId);
    boolean existsByTeacher_IdAndActiveTrue(Long teacherId);
    boolean existsByAcademicGroup_IdAndSubject_Id(
            Long academicGroupId,
            Long subjectId
    );
    boolean existsByAcademicGroup_IdAndSubject_IdAndIdNot(
            Long academicGroupId,
            Long subjectId,
            Long id
    );
    List<AcademicGroupSubject>
    findByAcademicGroup_IdOrderBySubject_SubjectNameAsc(
            Long academicGroupId
    );
    List<AcademicGroupSubject>
    findByAcademicGroup_IdAndActiveTrueOrderBySubject_SubjectNameAsc(
            Long academicGroupId
    );
    List<AcademicGroupSubject>
    findByTeacher_IdAndActiveTrueOrderByAcademicGroup_IdAsc(
            Long teacherId
    );
    List<AcademicGroupSubject>
    findByTeacher_IdAndAcademicGroup_IdAndActiveTrue(
            Long teacherId,
            Long academicGroupId
    );
    Optional<AcademicGroupSubject>
    findByIdAndTeacher_Id(Long id, Long teacherId);
    Optional<AcademicGroupSubject>
    findByIdAndActiveTrue(Long id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM AcademicGroupSubject a WHERE a.id = :id")
    Optional<AcademicGroupSubject> findByIdForUpdate(@Param("id") Long id);
}