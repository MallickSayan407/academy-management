package com.subrata.studentmanagement.service.impl;
import com.subrata.studentmanagement.dto.AcademicSessionRequestDTO;
import com.subrata.studentmanagement.dto.AcademicSessionResponseDTO;
import com.subrata.studentmanagement.entity.AcademicSession;
import com.subrata.studentmanagement.entity.Semester;
import com.subrata.studentmanagement.exception.AcademicSessionAlreadyExistsException;
import com.subrata.studentmanagement.exception.AcademicSessionNotFoundException;
import com.subrata.studentmanagement.repository.AcademicSessionRepository;
import com.subrata.studentmanagement.repository.SemesterRepository;
import com.subrata.studentmanagement.service.AcademicActivationLockService;
import com.subrata.studentmanagement.service.AcademicSessionService;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
@Service
@Transactional(readOnly = true)
public class AcademicSessionServiceImpl implements AcademicSessionService {
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id",
            "sessionName",
            "startDate",
            "endDate",
            "active"
    );
    private final AcademicSessionRepository academicSessionRepository;
    private final SemesterRepository semesterRepository;
    private final AcademicActivationLockService activationLockService;
    public AcademicSessionServiceImpl(
            AcademicSessionRepository academicSessionRepository,
            SemesterRepository semesterRepository,
            AcademicActivationLockService activationLockService
    ) {
        this.academicSessionRepository = academicSessionRepository;
        this.semesterRepository = semesterRepository;
        this.activationLockService = activationLockService;
    }
    @Override
    @Transactional
    public AcademicSessionResponseDTO createAcademicSession(
            AcademicSessionRequestDTO request
    ) {
        validateRequest(request);
        String sessionName = normalizeSessionName(request.sessionName());
        validateDateRange(request.startDate(), request.endDate());
        ensureSessionNameAvailable(sessionName, null);
        AcademicSession session = new AcademicSession();
        session.setSessionName(sessionName);
        session.setStartDate(request.startDate());
        session.setEndDate(request.endDate());
        session.setActive(false);
        try {
            return toResponseDTO(
                    academicSessionRepository.saveAndFlush(session)
            );
        } catch (DataIntegrityViolationException ex) {
            if (isSessionNameConstraintViolation(ex)) {
                throw new AcademicSessionAlreadyExistsException(
                        "Academic session already exists: " + sessionName
                );
            }
            throw ex;
        }
    }
    @Override
    public Page<AcademicSessionResponseDTO> getAllAcademicSessions(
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
        return academicSessionRepository.findAll(pageable)
                .map(this::toResponseDTO);
    }
    @Override
    public AcademicSessionResponseDTO getAcademicSessionById(Long id) {
        return toResponseDTO(findSessionById(id));
    }
    @Override
    @Transactional
    public AcademicSessionResponseDTO updateAcademicSession(
            Long id,
            AcademicSessionRequestDTO request
    ) {
        validateRequest(request);
        validateId(id);
        AcademicSession session = academicSessionRepository
                .findByIdForUpdate(id)
                .orElseThrow(() -> new AcademicSessionNotFoundException(
                        "Academic session not found with ID: " + id
                ));
        String sessionName = normalizeSessionName(request.sessionName());
        validateDateRange(request.startDate(), request.endDate());
        ensureSessionNameAvailable(sessionName, id);
        validateExistingSemesterDateRanges(
                id,
                request.startDate(),
                request.endDate()
        );
        session.setSessionName(sessionName);
        session.setStartDate(request.startDate());
        session.setEndDate(request.endDate());
        try {
            return toResponseDTO(
                    academicSessionRepository.saveAndFlush(session)
            );
        } catch (DataIntegrityViolationException ex) {
            if (isSessionNameConstraintViolation(ex)) {
                throw new AcademicSessionAlreadyExistsException(
                        "Academic session already exists: " + sessionName
                );
            }
            throw ex;
        }
    }
    @Override
    @Transactional
    public AcademicSessionResponseDTO updateAcademicSessionStatus(
            Long id,
            boolean active
    ) {
        validateId(id);
        // Always acquire the singleton lock before locking session rows.
        activationLockService.acquireActivationLock();
        AcademicSession targetSession = academicSessionRepository
                .findByIdForUpdate(id)
                .orElseThrow(() -> new AcademicSessionNotFoundException(
                        "Academic session not found with ID: " + id
                ));
        if (active) {
            activateSession(targetSession);
        } else {
            deactivateSession(targetSession);
        }
        return toResponseDTO(
                academicSessionRepository.saveAndFlush(targetSession)
        );
    }
    @Override
    public Optional<AcademicSessionResponseDTO> getActiveAcademicSession() {
        return academicSessionRepository.findByActiveTrue()
                .map(this::toResponseDTO);
    }
    private void activateSession(AcademicSession targetSession) {
        Optional<AcademicSession> currentActive =
                academicSessionRepository.findActiveSessionForUpdate();
        if (currentActive.isPresent()) {
            AcademicSession previousSession = currentActive.get();
            if (!previousSession.getId().equals(targetSession.getId())) {
                deactivateSession(previousSession);
                academicSessionRepository.saveAndFlush(previousSession);
            }
        }
        targetSession.setActive(true);
    }
    private void deactivateSession(AcademicSession session) {
        semesterRepository
                .findActiveSemesterForUpdate(session.getId())
                .ifPresent(activeSemester -> {
                    activeSemester.setActive(false);
                    semesterRepository.saveAndFlush(activeSemester);
                });
        session.setActive(false);
    }
    private void validateExistingSemesterDateRanges(
            Long sessionId,
            LocalDate sessionStartDate,
            LocalDate sessionEndDate
    ) {
        for (Semester semester :
                semesterRepository.findAllByAcademicSessionId(sessionId)) {
            if (semester.getStartDate().isBefore(sessionStartDate)
                    || semester.getEndDate().isAfter(sessionEndDate)) {
                throw new IllegalArgumentException(
                        "Academic session dates cannot exclude the date range "
                                + "of existing semester "
                                + semester.getSemesterNumber()
                                + "."
                );
            }
        }
    }
    private void ensureSessionNameAvailable(
            String sessionName,
            Long currentSessionId
    ) {
        academicSessionRepository
                .findBySessionNameIgnoreCase(sessionName)
                .ifPresent(existingSession -> {
                    if (currentSessionId == null
                            || !existingSession.getId()
                            .equals(currentSessionId)) {
                        throw new AcademicSessionAlreadyExistsException(
                                "Academic session already exists: "
                                        + sessionName
                        );
                    }
                });
    }
    private void validateRequest(AcademicSessionRequestDTO request) {
        if (request == null) {
            throw new IllegalArgumentException(
                    "Academic session request cannot be null."
            );
        }
    }
    private void validateDateRange(
            LocalDate startDate,
            LocalDate endDate
    ) {
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Academic session start date and end date are required."
            );
        }
        if (!endDate.isAfter(startDate)) {
            throw new IllegalArgumentException(
                    "Academic session end date must be after its start date."
            );
        }
    }
    private String normalizeSessionName(String sessionName) {
        if (sessionName == null || sessionName.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Academic session name cannot be empty."
            );
        }
        String normalizedName = sessionName.trim();
        if (normalizedName.length() > 20) {
            throw new IllegalArgumentException(
                    "Academic session name cannot exceed 20 characters."
            );
        }
        return normalizedName;
    }
    private AcademicSession findSessionById(Long id) {
        validateId(id);
        return academicSessionRepository.findById(id)
                .orElseThrow(() -> new AcademicSessionNotFoundException(
                        "Academic session not found with ID: " + id
                ));
    }
    private void validateId(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Academic session ID must be a positive number."
            );
        }
    }
    private boolean isSessionNameConstraintViolation(Throwable exception) {
        Throwable current = exception;
        while (current != null) {
            if (current instanceof ConstraintViolationException violation) {
                String constraintName = violation.getConstraintName();
                return constraintName != null
                        && constraintName.equalsIgnoreCase(
                                "uk_academic_session_name"
                        );
            }
            current = current.getCause();
        }
        return false;
    }
    private AcademicSessionResponseDTO toResponseDTO(
            AcademicSession session
    ) {
        return new AcademicSessionResponseDTO(
                session.getId(),
                session.getSessionName(),
                session.getStartDate(),
                session.getEndDate(),
                session.isActive()
        );
    }
}
