package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.AttendanceRequest;
import com.subrata.studentmanagement.dto.AttendanceResponse;
import com.subrata.studentmanagement.entity.AttendanceStatus;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.GlobalExceptionHandler;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import com.subrata.studentmanagement.security.CustomUserDetailsService;
import com.subrata.studentmanagement.security.SecurityConfig;
import com.subrata.studentmanagement.service.AttendanceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@WebMvcTest(AdminAttendanceController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@WithMockUser(username = "admin01", roles = "ADMIN")
class AdminAttendanceControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private AttendanceService attendanceService;
    @MockitoBean
    private UserAccountRepository userAccountRepository;
    @MockitoBean
    private AuthenticationManager authenticationManager;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;
    @BeforeEach
    void configureAuthenticatedTestAccount() {
        lenient().when(userAccountRepository.findByLoginId(any(String.class)))
                .thenAnswer(invocation -> {
                    String loginId = invocation.getArgument(0);
                    UserAccount account = new UserAccount(
                            loginId, "encoded-test-password", Role.ADMIN);
                    account.setEnabled(true);
                    account.setPasswordChangeRequired(false);
                    return Optional.of(account);
                });
    }
    private AttendanceResponse sampleResponse() {
        return new AttendanceResponse(
                200L,
                50L,
                "Test Student",
                100L,
                40L,
                LocalDate.of(2026, 7, 1),
                AttendanceStatus.PRESENT,
                "On time",
                "admin01",
                LocalDateTime.of(2026, 7, 1, 9, 0)
        );
    }
    @Test
    void adminShouldNotHaveAttendanceCreationEndpoint() throws Exception {
        mockMvc.perform(post("/api/admin/attendance")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "enrollmentId": 100,
                                  "attendanceDate": "2026-07-01",
                                  "status": "PRESENT"
                                }
                                """))
                .andExpect(status().isMethodNotAllowed());
    }
    @Test
    void adminShouldCorrectAttendance() throws Exception {
        when(attendanceService.updateAttendance(
                org.mockito.ArgumentMatchers.eq(200L),
                any(AttendanceRequest.class)))
                .thenReturn(sampleResponse());
        mockMvc.perform(put("/api/admin/attendance/200")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "enrollmentId": 100,
                                  "attendanceDate": "2026-07-01",
                                  "status": "PRESENT",
                                  "remarks": "Corrected"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(200));
        verify(attendanceService).updateAttendance(
                org.mockito.ArgumentMatchers.eq(200L),
                any(AttendanceRequest.class));
    }
    @Test
    void adminShouldRetrieveAllAttendance() throws Exception {
        when(attendanceService.getAllAttendance())
                .thenReturn(List.of(sampleResponse()));
        mockMvc.perform(get("/api/admin/attendance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentId").value(50));
        verify(attendanceService).getAllAttendance();
    }
    @Test
    void adminShouldRetrieveAttendanceByDateRange() throws Exception {
        when(attendanceService.getAttendanceByDateRange(
                LocalDate.of(2026, 7, 1),
                LocalDate.of(2026, 7, 31)))
                .thenReturn(List.of(sampleResponse()));
        mockMvc.perform(get("/api/admin/attendance")
                        .param("startDate", "2026-07-01")
                        .param("endDate", "2026-07-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].enrollmentId").value(100));
        verify(attendanceService).getAttendanceByDateRange(
                LocalDate.of(2026, 7, 1),
                LocalDate.of(2026, 7, 31));
    }

    @Test
    @WithMockUser(username = "teacher01", roles = "TEACHER")
    void teacherShouldNotAccessAdminAttendance() throws Exception {
        mockMvc.perform(get("/api/admin/attendance"))
                .andExpect(status().isForbidden());
    }
    @Test
    @WithMockUser(username = "student01", roles = "STUDENT")
    void studentShouldNotAccessAdminAttendance() throws Exception {
        mockMvc.perform(get("/api/admin/attendance"))
                .andExpect(status().isForbidden());
    }

@Test
    @WithMockUser(username = "teacher01", roles = "TEACHER")
    void teacherShouldNotCreateAttendanceUsingAdminRoute() throws Exception {
        mockMvc.perform(post("/api/admin/attendance")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "enrollmentId": 100,
                                  "attendanceDate": "2026-07-01",
                                  "status": "PRESENT"
                                }
                                """))
                .andExpect(status().isForbidden());
        org.mockito.Mockito.verifyNoInteractions(attendanceService);
    }
    @Test
    @WithMockUser(username = "student01", roles = "STUDENT")
    void studentShouldNotCreateAttendanceUsingAdminRoute() throws Exception {
        mockMvc.perform(post("/api/admin/attendance")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "enrollmentId": 100,
                                  "attendanceDate": "2026-07-01",
                                  "status": "PRESENT"
                                }
                                """))
                .andExpect(status().isForbidden());
        org.mockito.Mockito.verifyNoInteractions(attendanceService);
    }
    @Test
    @WithMockUser(username = "teacher01", roles = "TEACHER")
    void teacherShouldNotCorrectAttendanceUsingAdminRoute() throws Exception {
        mockMvc.perform(put("/api/admin/attendance/200")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "enrollmentId": 100,
                                  "attendanceDate": "2026-07-01",
                                  "status": "ABSENT"
                                }
                                """))
                .andExpect(status().isForbidden());
        org.mockito.Mockito.verifyNoInteractions(attendanceService);
    }
    @Test
    @WithMockUser(username = "student01", roles = "STUDENT")
    void studentShouldNotCorrectAttendanceUsingAdminRoute() throws Exception {
        mockMvc.perform(put("/api/admin/attendance/200")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "enrollmentId": 100,
                                  "attendanceDate": "2026-07-01",
                                  "status": "ABSENT"
                                }
                                """))
                .andExpect(status().isForbidden());
        org.mockito.Mockito.verifyNoInteractions(attendanceService);
    }
}