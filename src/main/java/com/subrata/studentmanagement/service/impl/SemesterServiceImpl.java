package com.subrata.studentmanagement.service.impl;
import com.subrata.studentmanagement.dto.SemesterRequestDTO;
import com.subrata.studentmanagement.dto.SemesterResponseDTO;
import com.subrata.studentmanagement.entity.AcademicSession;
import com.subrata.studentmanagement.entity.Semester;
import com.subrata.studentmanagement.exception.AcademicSessionNotFoundException;
import com.subrata.studentmanagement.exception.SemesterAlreadyExistsException;
import com.subrata.studentmanagement.exception.SemesterNotFoundException;
import com.subrata.studentmanagement.repository.AcademicSessionRepository;
import com.subrata.studentmanagement.repository.SemesterRepository;
import com.subrata.studentmanagement.service.AcademicActivationLockService;
import com.subrata.studentmanagement.service.SemesterService;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Set;
@Service
@Transactional(readOnly = true)
public class SemesterServiceImpl implements SemesterService {
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id",
            "semesterNumber",
            "semesterName",
            "startDate",
            "endDate",
            "active"
    );
    private final SemesterRepository semesterRepository;
    private final AcademicSessionRepository academicSessionRepository;
    private final AcademicActivationLockService activationLockService;
    public SemesterServiceImpl(
            SemesterRepository semesterRepository,
            AcademicSessionRepository academicSessionRepository,
            AcademicActivationLockService activationLockService
    ) {
        this.semesterRepository = semesterRepository;
        this.academicSessionRepository = academicSessionRepository;
        this.activationLockService = activationLockService;
    }
    @Override
    @Transactional
    public SemesterResponseDTO createSemester(SemesterRequestDTO request) {
        validateRequest(request);
        AcademicSession session = academicSessionRepository
                .findByIdForUpdate(request.academicSessionId())
                .orElseThrow(() -> new AcademicSessionNotFoundException(
                        "Academic session not found with ID: "
                                + request.academicSessionId()
                ));
        Integer semesterNumber = request.semesterNumber();
        String semesterName = normalizeSemesterName(request.semesterName());
        validateSemesterNumber(semesterNumber);
        validateDateRange(request.startDate(), request.endDate());
        validateDatesWithinSession(
                request.startDate(),
                request.endDate(),
                session
        );
        ensureSemesterNumberAvailable(
                session.getId(),
                semesterNumber,
                null
        );
        Semester semester = new Semester();
        semester.setAcademicSession(session);
        semester.setSemesterNumber(semesterNumber);
        semester.setSemesterName(semesterName);
        semester.setStartDate(request.startDate());
        semester.setEndDate(request.endDate());
        semester.setActive(false);
        try {
            return toResponseDTO(semesterRepository.saveAndFlush(semester));
        } catch (DataIntegrityViolationException ex) {
            if (isSemesterNumberConstraintViolation(ex)) {
                throw new SemesterAlreadyExistsException(
                        "Semester number " + semesterNumber
                                + " already exists in academic session "
                                + session.getId() + "."
                );
            }
            throw ex;
        }
    }
    @Override
    public Page<SemesterResponseDTO> getAllSemesters(
            int page,
            int size,
            String sortBy,
            String direction
    ) {
        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative."
            );
        }
        if (size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 100."
            );
        }
        if (sortBy == null || !ALLOWED_SORT_FIELDS.contains(sortBy)) {
            throw new IllegalArgumentException(
                    "Invalid sort field. Allowed fields: "
                            + ALLOWED_SORT_FIELDS
            );
        }
        if (direction == null
                || !(direction.equalsIgnoreCase("asc")
                || direction.equalsIgnoreCase("desc"))) {
            throw new IllegalArgumentException(
                    "Sort direction must be either 'asc' or 'desc'."
            );
        }
        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.fromString(direction), sortBy)
        );
        return semesterRepository.findAll(pageable)
                .map(this::toResponseDTO);
    }
    @Override
    public SemesterResponseDTO getSemesterById(Long id) {
        return toResponseDTO(findSemesterById(id));
    }
    @Override
    @Transactional
    public SemesterResponseDTO updateSemester(
            Long id,
            SemesterRequestDTO request
    ) {
        validateId(id);
        validateRequest(request);
        // Read the current parent ID before acquiring locks.
        Semester initialSemester = semesterRepository.findById(id)
                .orElseThrow(() -> new SemesterNotFoundException(
                        "Semester not found with ID: " + id
                ));
        Long originalSessionId =
                initialSemester.getAcademicSession().getId();
        // Lock order: parent academic session, then semester.
        AcademicSession session = academicSessionRepository
                .findByIdForUpdate(originalSessionId)
                .orElseThrow(() -> new AcademicSessionNotFoundException(
                        "Academic session not found with ID: "
                                + originalSessionId
                ));
        Semester semester = semesterRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new SemesterNotFoundException(
                        "Semester not found with ID: " + id
                ));
        // A semester cannot be reassigned to another academic session.
        if (!semester.getAcademicSession().getId()
                .equals(originalSessionId)) {
            throw new IllegalStateException(
                    "The semester's academic session changed unexpectedly. "
                            + "Please retry the operation."
            );
        }
        if (!request.academicSessionId().equals(originalSessionId)) {
            throw new IllegalArgumentException(
                    "A semester cannot be moved to another academic session."
            );
        }
        Integer semesterNumber = request.semesterNumber();
        String semesterName = normalizeSemesterName(request.semesterName());
        validateSemesterNumber(semesterNumber);
        validateDateRange(request.startDate(), request.endDate());
        validateDatesWithinSession(
                request.startDate(),
                request.endDate(),
                session
        );
        ensureSemesterNumberAvailable(
                originalSessionId,
                semesterNumber,
                id
        );
        semester.setSemesterNumber(semesterNumber);
        semester.setSemesterName(semesterName);
        semester.setStartDate(request.startDate());
        semester.setEndDate(request.endDate());
        try {
            return toResponseDTO(semesterRepository.saveAndFlush(semester));
        } catch (DataIntegrityViolationException ex) {
            if (isSemesterNumberConstraintViolation(ex)) {
                throw new SemesterAlreadyExistsException(
                        "Semester number " + semesterNumber
                                + " already exists in academic session "
                                + originalSessionId + "."
                );
            }
            throw ex;
        }
    }
    @Override
    @Transactional
    public SemesterResponseDTO updateSemesterStatus(
            Long id,
            boolean active
    ) {
        validateId(id);
        // Every semester activation/deactivation starts with the global lock.
        activationLockService.acquireActivationLock();
        Semester initialSemester = semesterRepository.findById(id)
                .orElseThrow(() -> new SemesterNotFoundException(
                        "Semester not found with ID: " + id
                ));
        Long sessionId = initialSemester.getAcademicSession().getId();
        // Maintain the global lock order:
        // activation lock -> parent session -> semester.
        AcademicSession session = academicSessionRepository
                .findByIdForUpdate(sessionId)
                .orElseThrow(() -> new AcademicSessionNotFoundException(
                        "Academic session not found with ID: " + sessionId
                ));
        Semester semester = semesterRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new SemesterNotFoundException(
                        "Semester not found with ID: " + id
                ));
        if (!semester.getAcademicSession().getId().equals(sessionId)) {
            throw new IllegalStateException(
                    "The semester's academic session changed unexpectedly. "
                            + "Please retry the operation."
            );
        }
        if (active) {
            if (!session.isActive()) {
                throw new IllegalStateException(
                        "A semester cannot be activated while its academic "
                                + "session is inactive."
                );
            }
            semesterRepository
                    .findActiveSemesterForUpdate(sessionId)
                    .ifPresent(currentActiveSemester -> {
                        if (!currentActiveSemester.getId()
                                .equals(semester.getId())) {
                            currentActiveSemester.setActive(false);
                            semesterRepository.saveAndFlush(
                                    currentActiveSemester
                            );
                        }
                    });
            semester.setActive(true);
        } else {
            semester.setActive(false);
        }
        return toResponseDTO(semesterRepository.saveAndFlush(semester));
    }
    @Override
    public List<SemesterResponseDTO> getSemestersByAcademicSession(
            Long academicSessionId
    ) {
        AcademicSession session = findSessionById(academicSessionId);
        return semesterRepository.findAllByAcademicSessionId(session.getId())
                .stream()
                .map(this::toResponseDTO)
                .toList();
    }
    @Override
    public List<SemesterResponseDTO> getActiveSemestersByAcademicSession(
            Long academicSessionId
    ) {
        AcademicSession session = findSessionById(academicSessionId);
        return semesterRepository.findAllByAcademicSessionId(session.getId())
                .stream()
                .filter(Semester::isActive)
                .map(this::toResponseDTO)
                .toList();
    }
    private Semester findSemesterById(Long id) {
        validateId(id);
        return semesterRepository.findById(id)
                .orElseThrow(() -> new SemesterNotFoundException(
                        "Semester not found with ID: " + id
                ));
    }
    private AcademicSession findSessionById(Long id) {
        validateId(id);
        return academicSessionRepository.findById(id)
                .orElseThrow(() -> new AcademicSessionNotFoundException(
                        "Academic session not found with ID: " + id
                ));
    }
    private void ensureSemesterNumberAvailable(
            Long academicSessionId,
            Integer semesterNumber,
            Long currentSemesterId
    ) {
        semesterRepository
                .findAllByAcademicSessionId(academicSessionId)
                .stream()
                .filter(existing -> existing.getSemesterNumber()
                        .equals(semesterNumber))
                .filter(existing -> currentSemesterId == null
                        || !existing.getId().equals(currentSemesterId))
                .findFirst()
                .ifPresent(existing -> {
                    throw new SemesterAlreadyExistsException(
                            "Semester number " + semesterNumber
                                    + " already exists in academic session "
                                    + academicSessionId + "."
                    );
                });
    }
    private void validateRequest(SemesterRequestDTO request) {
        if (request == null) {
            throw new IllegalArgumentException(
                    "Semester request cannot be null."
            );
        }
        validateId(request.academicSessionId());
    }
    private void validateId(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "ID must be a positive number."
            );
        }
    }
    private void validateSemesterNumber(Integer semesterNumber) {
        if (semesterNumber == null || semesterNumber < 1) {
            throw new IllegalArgumentException(
                    "Semester number must be at least 1."
            );
        }
    }
    private String normalizeSemesterName(String semesterName) {
        if (semesterName == null || semesterName.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Semester name cannot be empty."
            );
        }
        String normalizedName = semesterName.trim();
        if (normalizedName.length() > 50) {
            throw new IllegalArgumentException(
                    "Semester name cannot exceed 50 characters."
            );
        }
        return normalizedName;
    }
    private void validateDateRange(
            LocalDate startDate,
            LocalDate endDate
    ) {
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Semester start date and end date are required."
            );
        }
        if (!endDate.isAfter(startDate)) {
            throw new IllegalArgumentException(
                    "Semester end date must be after its start date."
            );
        }
    }
    private void validateDatesWithinSession(
            LocalDate semesterStartDate,
            LocalDate semesterEndDate,
            AcademicSession session
    ) {
        if (semesterStartDate.isBefore(session.getStartDate())
                || semesterEndDate.isAfter(session.getEndDate())) {
            throw new IllegalArgumentException(
                    "Semester dates must fall entirely within the academic "
                            + "session date range ("
                            + session.getStartDate() + " to "
                            + session.getEndDate() + ")."
            );
        }
    }
    private boolean isSemesterNumberConstraintViolation(
            Throwable exception
    ) {
        Throwable current = exception;
        while (current != null) {
            if (current instanceof ConstraintViolationException violation) {
                String constraintName = violation.getConstraintName();
                return constraintName != null
                        && constraintName.equalsIgnoreCase(
                                "uk_semester_session_number"
                        );
            }
            current = current.getCause();
        }
        return false;
    }
    private SemesterResponseDTO toResponseDTO(Semester semester) {
        AcademicSession session = semester.getAcademicSession();
        return new SemesterResponseDTO(
                semester.getId(),
                session.getId(),
                session.getSessionName(),
                semester.getSemesterNumber(),
                semester.getSemesterName(),
                semester.getStartDate(),
                semester.getEndDate(),
                semester.isActive()
        );
    }
}