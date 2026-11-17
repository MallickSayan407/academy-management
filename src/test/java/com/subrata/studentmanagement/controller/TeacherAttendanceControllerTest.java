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
@WebMvcTest(TeacherAttendanceController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@WithMockUser(username = "teacher01", roles = "TEACHER")
class TeacherAttendanceControllerTest {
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
                            loginId, "encoded-test-password", Role.TEACHER);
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
    void teacherShouldRecordAttendance() throws Exception {
        when(attendanceService.recordAttendance(
                any(AttendanceRequest.class),
                org.mockito.ArgumentMatchers.eq("teacher01"),
                org.mockito.ArgumentMatchers.eq(Role.TEACHER)))
                .thenReturn(sampleResponse());
        mockMvc.perform(post("/api/teacher/attendance")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "enrollmentId": 100,
                                  "attendanceDate": "2026-07-01",
                                  "status": "PRESENT",
                                  "remarks": "On time"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enrollmentId").value(100))
                .andExpect(jsonPath("$.academicGroupId").value(40));
        verify(attendanceService).recordAttendance(
                any(AttendanceRequest.class),
                org.mockito.ArgumentMatchers.eq("teacher01"),
                org.mockito.ArgumentMatchers.eq(Role.TEACHER));
    }
    @Test
    void teacherShouldRejectMissingEnrollmentId() throws Exception {
        mockMvc.perform(post("/api/teacher/attendance")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "attendanceDate": "2026-07-01",
                                  "status": "PRESENT"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }
    @Test
    void teacherShouldRetrieveAssignedGroupAttendance() throws Exception {
        when(attendanceService.getTeacherAttendance(
                "teacher01", null, null))
                .thenReturn(List.of(sampleResponse()));
        mockMvc.perform(get("/api/teacher/attendance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].academicGroupId").value(40));
        verify(attendanceService).getTeacherAttendance(
                "teacher01", null, null);
    }
    @Test
    void teacherShouldRetrieveAttendanceByDateRange() throws Exception {
        when(attendanceService.getTeacherAttendance(
                "teacher01",
                LocalDate.of(2026, 7, 1),
                LocalDate.of(2026, 7, 31)))
                .thenReturn(List.of(sampleResponse()));
        mockMvc.perform(get("/api/teacher/attendance")
                        .param("startDate", "2026-07-01")
                        .param("endDate", "2026-07-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentId").value(50));
        verify(attendanceService).getTeacherAttendance(
                "teacher01",
                LocalDate.of(2026, 7, 1),
                LocalDate.of(2026, 7, 31));
    }
    @Test
    void teacherShouldCorrectAttendance() throws Exception {
        when(attendanceService.updateTeacherAttendance(
                org.mockito.ArgumentMatchers.eq(200L),
                any(AttendanceRequest.class),
                org.mockito.ArgumentMatchers.eq("teacher01")))
                .thenReturn(sampleResponse());
        mockMvc.perform(put("/api/teacher/attendance/200")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "enrollmentId": 100,
                                  "attendanceDate": "2026-07-01",
                                  "status": "LATE",
                                  "remarks": "Corrected"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(200));
        verify(attendanceService).updateTeacherAttendance(
                org.mockito.ArgumentMatchers.eq(200L),
                any(AttendanceRequest.class),
                org.mockito.ArgumentMatchers.eq("teacher01"));
    }
    @Test
    @WithMockUser(username = "admin01", roles = "ADMIN")
    void adminShouldNotAccessTeacherAttendance() throws Exception {
        mockMvc.perform(get("/api/teacher/attendance"))
                .andExpect(status().isForbidden());
    }
    @Test
    @WithMockUser(username = "student01", roles = "STUDENT")
    void studentShouldNotAccessTeacherAttendance() throws Exception {
        mockMvc.perform(get("/api/teacher/attendance"))
                .andExpect(status().isForbidden());
    }

@Test
    @WithMockUser(username = "admin01", roles = "ADMIN")
    void adminShouldNotCreateAttendanceUsingTeacherRoute() throws Exception {
        mockMvc.perform(post("/api/teacher/attendance")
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
    void studentShouldNotCreateAttendanceUsingTeacherRoute() throws Exception {
        mockMvc.perform(post("/api/teacher/attendance")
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
    @WithMockUser(username = "admin01", roles = "ADMIN")
    void adminShouldNotCorrectAttendanceUsingTeacherRoute() throws Exception {
        mockMvc.perform(put("/api/teacher/attendance/200")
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
    void studentShouldNotCorrectAttendanceUsingTeacherRoute() throws Exception {
        mockMvc.perform(put("/api/teacher/attendance/200")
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