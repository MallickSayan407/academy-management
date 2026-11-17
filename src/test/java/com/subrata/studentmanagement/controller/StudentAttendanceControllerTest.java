package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.AttendanceResponse;
import com.subrata.studentmanagement.dto.AttendanceSummaryResponse;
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
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@WebMvcTest(StudentAttendanceController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@WithMockUser(username = "student01", roles = "STUDENT")
class StudentAttendanceControllerTest {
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
                            loginId, "encoded-test-password", Role.STUDENT);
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
                "teacher01",
                LocalDateTime.of(2026, 7, 1, 9, 0)
        );
    }
    @Test
    void studentShouldRetrieveOwnAttendance() throws Exception {
        when(attendanceService.getStudentAttendance(
                "student01", null, null))
                .thenReturn(List.of(sampleResponse()));
        mockMvc.perform(get("/api/student/attendance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentId").value(50))
                .andExpect(jsonPath("$[0].enrollmentId").value(100));
        verify(attendanceService).getStudentAttendance(
                "student01", null, null);
    }
    @Test
    void studentShouldRetrieveAttendanceByDateRange() throws Exception {
        when(attendanceService.getStudentAttendance(
                "student01",
                LocalDate.of(2026, 7, 1),
                LocalDate.of(2026, 7, 31)))
                .thenReturn(List.of(sampleResponse()));
        mockMvc.perform(get("/api/student/attendance")
                        .param("startDate", "2026-07-01")
                        .param("endDate", "2026-07-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("PRESENT"));
        verify(attendanceService).getStudentAttendance(
                "student01",
                LocalDate.of(2026, 7, 1),
                LocalDate.of(2026, 7, 31));
    }
    @Test
    void studentShouldRetrieveOwnAttendanceSummary() throws Exception {
        when(attendanceService.getStudentSummary("student01"))
                .thenReturn(new AttendanceSummaryResponse(
                        50L,
                        10,
                        7,
                        2,
                        1,
                        0,
                        new BigDecimal("80.00")
                ));
        mockMvc.perform(get("/api/student/attendance/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentId").value(50))
                .andExpect(jsonPath("$.totalRecords").value(10))
                .andExpect(jsonPath("$.present").value(7))
                .andExpect(jsonPath("$.absent").value(2))
                .andExpect(jsonPath("$.late").value(1))
                .andExpect(jsonPath("$.attendancePercentage").value(80.00));
        verify(attendanceService).getStudentSummary("student01");
    }
    @Test
    @WithMockUser(username = "admin01", roles = "ADMIN")
    void adminShouldNotAccessStudentAttendanceEndpoint() throws Exception {
        mockMvc.perform(get("/api/student/attendance"))
                .andExpect(status().isForbidden());
    }
    @Test
    @WithMockUser(username = "teacher01", roles = "TEACHER")
    void teacherShouldNotAccessStudentAttendanceEndpoint() throws Exception {
        mockMvc.perform(get("/api/student/attendance"))
                .andExpect(status().isForbidden());
    }

@Test
    @WithMockUser(username = "admin01", roles = "ADMIN")
    void adminShouldNotCreateAttendanceUsingStudentRoute() throws Exception {
        mockMvc.perform(post("/api/student/attendance")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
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
    void teacherShouldNotCreateAttendanceUsingStudentRoute() throws Exception {
        mockMvc.perform(post("/api/student/attendance")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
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
    @WithMockUser(username = "admin01", roles = "ADMIN")
    void adminShouldNotCorrectAttendanceUsingStudentRoute() throws Exception {
        mockMvc.perform(put("/api/student/attendance")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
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
    @WithMockUser(username = "teacher01", roles = "TEACHER")
    void teacherShouldNotCorrectAttendanceUsingStudentRoute() throws Exception {
        mockMvc.perform(put("/api/student/attendance")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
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
    void studentShouldNotCreateAttendanceUsingStudentRoute() throws Exception {
        mockMvc.perform(post("/api/student/attendance")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "enrollmentId": 100,
                                  "attendanceDate": "2026-07-01",
                                  "status": "PRESENT"
                                }
                                """))
                .andExpect(status().isMethodNotAllowed());
        org.mockito.Mockito.verifyNoInteractions(attendanceService);
    }
    @Test
    void studentShouldNotCorrectAttendanceUsingStudentRoute() throws Exception {
        mockMvc.perform(put("/api/student/attendance")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "enrollmentId": 100,
                                  "attendanceDate": "2026-07-01",
                                  "status": "ABSENT"
                                }
                                """))
                .andExpect(status().isMethodNotAllowed());
        org.mockito.Mockito.verifyNoInteractions(attendanceService);
    }
}