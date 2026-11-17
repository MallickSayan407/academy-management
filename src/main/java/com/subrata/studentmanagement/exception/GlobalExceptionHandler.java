package com.subrata.studentmanagement.exception;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
@RestControllerAdvice
public class GlobalExceptionHandler {
    // ============================================================
    // STUDENT NOT FOUND - 404
    // ============================================================
    @ExceptionHandler(StudentNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleStudentNotFound(
            StudentNotFoundException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.NOT_FOUND.value(),
                "Not Found",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }
    // ============================================================
    // TEACHER NOT FOUND - 404
    // ============================================================
    @ExceptionHandler(TeacherNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleTeacherNotFound(
            TeacherNotFoundException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.NOT_FOUND.value(),
                "Not Found",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }
    // ============================================================
    // DEPARTMENT NOT FOUND - 404
    // ============================================================
    @ExceptionHandler(DepartmentNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleDepartmentNotFound(
            DepartmentNotFoundException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.NOT_FOUND.value(),
                "Not Found",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }
    // ============================================================
    // DEPARTMENT DUPLICATE CODE - 409
    // ============================================================
    @ExceptionHandler(DepartmentAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleDepartmentAlreadyExists(
            DepartmentAlreadyExistsException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.CONFLICT.value(),
                "Conflict",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }
    // ============================================================
    // STUDENT DUPLICATE EMAIL - 409
    // ============================================================
    @ExceptionHandler(EmailAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleEmailAlreadyExists(
            EmailAlreadyExistsException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.CONFLICT.value(),
                "Conflict",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }
    // ============================================================
    // TEACHER DUPLICATE EMAIL - 409
    // ============================================================
    @ExceptionHandler(TeacherEmailAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleTeacherEmailAlreadyExists(
            TeacherEmailAlreadyExistsException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.CONFLICT.value(),
                "Conflict",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }
    // ============================================================
    // ============================================================
    // ACADEMIC SESSION NOT FOUND - 404
    // ============================================================
    @ExceptionHandler(AcademicSessionNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleAcademicSessionNotFound(
            AcademicSessionNotFoundException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.NOT_FOUND.value(),
                "Not Found",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }
    // ============================================================
    // ACADEMIC SESSION DUPLICATE - 409
    // ============================================================
    @ExceptionHandler(AcademicSessionAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleAcademicSessionAlreadyExists(
            AcademicSessionAlreadyExistsException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.CONFLICT.value(),
                "Conflict",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }
    // ============================================================
    // SEMESTER NOT FOUND - 404
    // ============================================================
    @ExceptionHandler(SemesterNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleSemesterNotFound(
            SemesterNotFoundException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.NOT_FOUND.value(),
                "Not Found",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }
    // ============================================================
    // SEMESTER DUPLICATE - 409
    // ============================================================
    @ExceptionHandler(SemesterAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleSemesterAlreadyExists(
            SemesterAlreadyExistsException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.CONFLICT.value(),
                "Conflict",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }    // ============================================================
    // ACADEMIC GROUP NOT FOUND - 404
    // ============================================================
    @ExceptionHandler(AcademicGroupNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleAcademicGroupNotFound(
            AcademicGroupNotFoundException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.NOT_FOUND.value(),
                "Not Found",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }
    // ============================================================
    // ACADEMIC GROUP DUPLICATE - 409
    // ============================================================
    @ExceptionHandler(AcademicGroupAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleAcademicGroupAlreadyExists(
            AcademicGroupAlreadyExistsException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.CONFLICT.value(),
                "Conflict",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }
    // ============================================================
    // CLASS TEACHER ALREADY ASSIGNED - 409
    // ============================================================
    // ============================================================
    // ACADEMIC GROUP IN USE - 409
    // ============================================================
    @ExceptionHandler(AcademicGroupInUseException.class)
    public ResponseEntity<ErrorResponse> handleAcademicGroupInUse(
            AcademicGroupInUseException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.CONFLICT.value(),
                "Conflict",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }
    @ExceptionHandler(ClassTeacherAlreadyAssignedException.class)
    public ResponseEntity<ErrorResponse> handleClassTeacherAlreadyAssigned(
            ClassTeacherAlreadyAssignedException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.CONFLICT.value(),
                "Conflict",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }    // VALIDATION ERROR - 400
    // ============================================================
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationErrors(
            MethodArgumentNotValidException ex) {
        Map<String, String> validationErrors = new HashMap<>();
        ex.getBindingResult()
                .getFieldErrors()
                .forEach(error ->
                        validationErrors.put(
                                error.getField(),
                                error.getDefaultMessage()
                        )
                );
        Map<String, Object> response = new HashMap<>();
        response.put("timestamp", LocalDateTime.now());
        response.put("status", HttpStatus.BAD_REQUEST.value());
        response.put("error", "Bad Request");
        response.put("message", "Validation failed");
        response.put("errors", validationErrors);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }
    // ============================================================
    // ILLEGAL ARGUMENT - 400
    // ============================================================
    // ============================================================
    // INVALID REQUEST PARAMETER TYPE - 400
    // ============================================================
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentTypeMismatch(
            MethodArgumentTypeMismatchException ex) {
        String message = "Invalid value for parameter: " + ex.getName();
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.BAD_REQUEST.value(),
                "Bad Request",
                message
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(
            IllegalArgumentException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.BAD_REQUEST.value(),
                "Bad Request",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }
    // ============================================================
    // INVALID JSON OR REQUEST BODY - 400
    // ============================================================
    @ExceptionHandler(org.springframework.http.converter.HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleHttpMessageNotReadable(
            org.springframework.http.converter.HttpMessageNotReadableException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.BAD_REQUEST.value(),
                "Bad Request",
                "Invalid request body or unsupported field value"
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }    // ============================================================
    // USER ACCOUNT NOT FOUND - 404
    // ============================================================
    @ExceptionHandler(UserAccountNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleUserAccountNotFound(
            UserAccountNotFoundException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.NOT_FOUND.value(),
                "Not Found",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }
    // ============================================================
    // ACCOUNT LINK CONFLICT - 409
    // ============================================================
    @ExceptionHandler(AccountLinkConflictException.class)
    public ResponseEntity<ErrorResponse> handleAccountLinkConflict(
            AccountLinkConflictException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.CONFLICT.value(),
                "Conflict",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }
    // ============================================================
    // ATTENDANCE DUPLICATE CONFLICT - 409
    // ============================================================
    @ExceptionHandler(AttendanceConflictException.class)
    public ResponseEntity<ErrorResponse> handleAttendanceConflict(
            AttendanceConflictException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.CONFLICT.value(),
                "Conflict",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }
    // ============================================================
    // ACCOUNT ROLE ERROR - 403
    // ============================================================
    @ExceptionHandler(AccountRoleException.class)
    public ResponseEntity<ErrorResponse> handleAccountRoleError(
            AccountRoleException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.FORBIDDEN.value(),
                "Forbidden",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
    }
    // ============================================================
    // STUDENT ENROLLMENT NOT FOUND - 404
    // ============================================================
    @ExceptionHandler(StudentEnrollmentNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleStudentEnrollmentNotFound(
            StudentEnrollmentNotFoundException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.NOT_FOUND.value(),
                "Not Found",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }
    // ============================================================
    // STUDENT ALREADY ENROLLED - 409
    // ============================================================
    @ExceptionHandler(StudentAlreadyEnrolledException.class)
    public ResponseEntity<ErrorResponse> handleStudentAlreadyEnrolled(
            StudentAlreadyEnrolledException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.CONFLICT.value(),
                "Conflict",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }    // ============================================================
    // STUDENT ACADEMIC PROGRESSION NOT FOUND - 404
    // ============================================================
    @ExceptionHandler(StudentAcademicProgressionNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleProgressionNotFound(
            StudentAcademicProgressionNotFoundException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.NOT_FOUND.value(),
                "Not Found",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }
    // ============================================================
    // STUDENT ACADEMIC PROGRESSION ALREADY EXISTS - 409
    // ============================================================
    @ExceptionHandler(StudentAcademicProgressionAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleProgressionAlreadyExists(
            StudentAcademicProgressionAlreadyExistsException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.CONFLICT.value(),
                "Conflict",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }
    // ============================================================
    // STUDENT ENROLLMENT NOT COMPLETED - 409
    // ============================================================
    @ExceptionHandler(StudentEnrollmentNotCompletedException.class)
    public ResponseEntity<ErrorResponse> handleEnrollmentNotCompleted(
            StudentEnrollmentNotCompletedException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.CONFLICT.value(),
                "Conflict",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }    // ============================================================
    // SUBJECT NOT FOUND - 404
    // ============================================================
    @ExceptionHandler(SubjectNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleSubjectNotFound(
            SubjectNotFoundException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.NOT_FOUND.value(),
                "Not Found",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }
    @ExceptionHandler(AcademicGroupSubjectNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleAcademicGroupSubjectNotFound(
            AcademicGroupSubjectNotFoundException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.NOT_FOUND.value(),
                "Not Found",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }
    // ============================================================
    // SUBJECT DUPLICATE - 409
    // ============================================================
    @ExceptionHandler(SubjectAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleSubjectAlreadyExists(
            SubjectAlreadyExistsException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.CONFLICT.value(),
                "Conflict",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }
    @ExceptionHandler(AcademicGroupSubjectAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleAcademicGroupSubjectAlreadyExists(
            AcademicGroupSubjectAlreadyExistsException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.CONFLICT.value(),
                "Conflict",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }    // ============================================================
        // ============================================================
    // ASSIGNMENT NOT FOUND - 404
    // ============================================================
    @ExceptionHandler(AssignmentNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleAssignmentNotFound(AssignmentNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                new ErrorResponse(LocalDateTime.now(), 404, "Not Found", ex.getMessage()));
    }
    // ============================================================
    // ASSIGNMENT SUBMISSION NOT FOUND - 404
    // ============================================================
    @ExceptionHandler(AssignmentSubmissionNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleAssignmentSubmissionNotFound(AssignmentSubmissionNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                new ErrorResponse(LocalDateTime.now(), 404, "Not Found", ex.getMessage()));
    }
    // ============================================================
    // SUBMISSION ATTEMPT NOT FOUND - 404
    // ============================================================
    @ExceptionHandler(AssignmentSubmissionAttemptNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleAssignmentSubmissionAttemptNotFound(AssignmentSubmissionAttemptNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                new ErrorResponse(LocalDateTime.now(), 404, "Not Found", ex.getMessage()));
    }
    // ============================================================
    // SUBJECT OFFERING NOT FOUND - 404
    // ============================================================
    @ExceptionHandler(AcademicGroupSubjectOfferingNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleSubjectOfferingNotFound(AcademicGroupSubjectOfferingNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                new ErrorResponse(LocalDateTime.now(), 404, "Not Found", ex.getMessage()));
    }
    // ============================================================
    // ASSIGNMENT OPERATION NOT ALLOWED - 409
    // ============================================================
    @ExceptionHandler(AssignmentOperationNotAllowedException.class)
    public ResponseEntity<ErrorResponse> handleAssignmentOperationNotAllowed(AssignmentOperationNotAllowedException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(
                new ErrorResponse(LocalDateTime.now(), 409, "Conflict", ex.getMessage()));
    }// METHOD NOT SUPPORTED - 405
// ============================================================
@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
public ResponseEntity<ErrorResponse> handleMethodNotSupported(
        HttpRequestMethodNotSupportedException ex) {
    ErrorResponse error = new ErrorResponse(
            LocalDateTime.now(),
            HttpStatus.METHOD_NOT_ALLOWED.value(),
            "Method Not Allowed",
            "Request method is not supported for this endpoint"
    );
    return ResponseEntity
            .status(HttpStatus.METHOD_NOT_ALLOWED)
            .body(error);
}
    // LEAVE REQUEST NOT FOUND - 404
    @ExceptionHandler(LeaveRequestNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleLeaveRequestNotFound(
            LeaveRequestNotFoundException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.NOT_FOUND.value(),
                "Not Found",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }
    // LEAVE WORKFLOW CONFLICT - 409
    @ExceptionHandler(LeaveConflictException.class)
    public ResponseEntity<ErrorResponse> handleLeaveConflict(
            LeaveConflictException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.CONFLICT.value(),
                "Conflict",
                ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }
    // RESOURCE NOT FOUND - 404
    // ============================================================
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResourceFound(
            NoResourceFoundException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.NOT_FOUND.value(),
                "Not Found",
                "Requested resource was not found"
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }
    // GENERAL EXCEPTION - 500
    // ============================================================
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneralException(
            Exception ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Internal Server Error",
                "An unexpected error occurred"
        );
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(error);
    }
}