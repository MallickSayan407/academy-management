package com.subrata.studentmanagement.exception;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
}