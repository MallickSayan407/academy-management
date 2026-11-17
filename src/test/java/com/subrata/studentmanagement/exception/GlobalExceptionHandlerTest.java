package com.subrata.studentmanagement.exception;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpMethod;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler =
            new GlobalExceptionHandler();
    @Test
    void missingStudentShouldReturn404() {
        ResponseEntity<ErrorResponse> response =
                handler.handleStudentNotFound(
                        new StudentNotFoundException("Student not found"));
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(404, response.getBody().getStatus());
        assertEquals("Not Found", response.getBody().getError());
        assertEquals("Student not found", response.getBody().getMessage());
    }
    @Test
    void missingUserAccountShouldReturn404() {
        ResponseEntity<ErrorResponse> response =
                handler.handleUserAccountNotFound(
                        new UserAccountNotFoundException("User account not found"));
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(404, response.getBody().getStatus());
        assertEquals("Not Found", response.getBody().getError());
        assertEquals("User account not found",
                response.getBody().getMessage());
    }
    @Test
    void accountLinkConflictShouldReturn409() {
        String message = "This student record is already linked to another account";
        ResponseEntity<ErrorResponse> response =
                handler.handleAccountLinkConflict(
                        new AccountLinkConflictException(message));
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(409, response.getBody().getStatus());
        assertEquals("Conflict", response.getBody().getError());
        assertEquals(message, response.getBody().getMessage());
    }
    @Test
    void attendanceConflictShouldReturn409() {
        String message = "Attendance already exists for this student and date";
        ResponseEntity<ErrorResponse> response =
                handler.handleAttendanceConflict(
                        new AttendanceConflictException(message));
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(409, response.getBody().getStatus());
        assertEquals("Conflict", response.getBody().getError());
        assertEquals(message, response.getBody().getMessage());
    }
    @Test
    void accountRoleErrorShouldReturn403() {
        String message =
                "Only STUDENT accounts can be linked to student records";
        ResponseEntity<ErrorResponse> response =
                handler.handleAccountRoleError(
                        new AccountRoleException(message));
        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(403, response.getBody().getStatus());
        assertEquals("Forbidden", response.getBody().getError());
        assertEquals(message, response.getBody().getMessage());
    }
    @Test
    void illegalArgumentShouldStillReturn400() {
        ResponseEntity<ErrorResponse> response =
                handler.handleIllegalArgument(
                        new IllegalArgumentException("Invalid argument"));
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(400, response.getBody().getStatus());
        assertEquals("Bad Request", response.getBody().getError());
        assertEquals("Invalid argument", response.getBody().getMessage());
    }
    @Test
    void missingAcademicGroupShouldReturn404() {
        String message = "Academic group not found with ID: 999";
        ResponseEntity<ErrorResponse> response =
                handler.handleAcademicGroupNotFound(
                        new AcademicGroupNotFoundException(message));
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(404, response.getBody().getStatus());
        assertEquals("Not Found", response.getBody().getError());
        assertEquals(message, response.getBody().getMessage());
    }
    @Test
    void duplicateAcademicGroupShouldReturn409() {
        String message =
                "An academic group already exists for this department and semester";
        ResponseEntity<ErrorResponse> response =
                handler.handleAcademicGroupAlreadyExists(
                        new AcademicGroupAlreadyExistsException(message));
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(409, response.getBody().getStatus());
        assertEquals("Conflict", response.getBody().getError());
        assertEquals(message, response.getBody().getMessage());
    }
    @Test
    void academicGroupInUseShouldReturn409() {
        String message = "Academic group already has dependent records";
        ResponseEntity<ErrorResponse> response = handler.handleAcademicGroupInUse(
                new com.subrata.studentmanagement.exception.AcademicGroupInUseException(message)
        );
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(409, response.getBody().getStatus());
        assertEquals("Conflict", response.getBody().getError());
        assertEquals(message, response.getBody().getMessage());
    }
    @Test
    void classTeacherAlreadyAssignedShouldReturn409() {
        String message =
                "This teacher is already assigned as class teacher to another academic group";
        ResponseEntity<ErrorResponse> response =
                handler.handleClassTeacherAlreadyAssigned(
                        new ClassTeacherAlreadyAssignedException(message));
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(409, response.getBody().getStatus());
        assertEquals("Conflict", response.getBody().getError());
        assertEquals(message, response.getBody().getMessage());
    }
    @Test
    void unsupportedHttpMethodShouldReturn405() {
        ResponseEntity<ErrorResponse> response =
                handler.handleMethodNotSupported(
                        new HttpRequestMethodNotSupportedException("POST"));
        assertEquals(HttpStatus.METHOD_NOT_ALLOWED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(405, response.getBody().getStatus());
        assertEquals("Method Not Allowed", response.getBody().getError());
    }
    @Test
    void missingResourceShouldReturn404() {
        ResponseEntity<ErrorResponse> response =
                handler.handleNoResourceFound(
                        new NoResourceFoundException(
                                HttpMethod.PATCH,
                                "/api/admin/leave-requests/101/review"));
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(404, response.getBody().getStatus());
        assertEquals("Not Found", response.getBody().getError());
        assertEquals("Requested resource was not found",
                response.getBody().getMessage());
    }    @Test
    void leaveRequestNotFoundShouldReturn404() {
        String message = "Leave request not found";
        ResponseEntity<ErrorResponse> response =
                handler.handleLeaveRequestNotFound(
                        new com.subrata.studentmanagement.exception.LeaveRequestNotFoundException(message));
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(404, response.getBody().getStatus());
        assertEquals("Not Found", response.getBody().getError());
        assertEquals(message, response.getBody().getMessage());
    }
    @Test
    void leaveConflictShouldReturn409() {
        String message = "An overlapping leave request already exists";
        ResponseEntity<ErrorResponse> response =
                handler.handleLeaveConflict(
                        new com.subrata.studentmanagement.exception.LeaveConflictException(message));
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(409, response.getBody().getStatus());
        assertEquals("Conflict", response.getBody().getError());
        assertEquals(message, response.getBody().getMessage());
    }}