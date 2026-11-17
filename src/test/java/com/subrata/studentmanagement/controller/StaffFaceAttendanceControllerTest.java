package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.GlobalExceptionHandler;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import com.subrata.studentmanagement.security.CustomUserDetailsService;
import com.subrata.studentmanagement.security.SecurityConfig;
import com.subrata.studentmanagement.service.face.StaffFaceAttendanceService;
import com.subrata.studentmanagement.service.face.StaffFaceAttendanceTransactionService;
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
import java.util.Optional;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
@WebMvcTest(StaffFaceAttendanceController.class)
@Import({
        SecurityConfig.class,
        GlobalExceptionHandler.class
})
@WithMockUser(username = "admin01", roles = "ADMIN")
class StaffFaceAttendanceControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private StaffFaceAttendanceService attendanceService;
    @MockitoBean
    private UserAccountRepository userAccountRepository;
    @MockitoBean
    private AuthenticationManager authenticationManager;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;
    @BeforeEach
    void configureAuthenticatedTestAccount() {
        lenient()
                .when(userAccountRepository.findByLoginId(any(String.class)))
                .thenAnswer(invocation -> {
                    String loginId = invocation.getArgument(0);
                    Role role = loginId.equals("teacher01")
                            ? Role.TEACHER
                            : Role.ADMIN;
                    UserAccount account = new UserAccount(
                            loginId,
                            "encoded-test-password",
                            role
                    );
                    account.setEnabled(true);
                    account.setPasswordChangeRequired(loginId.equals("must-change"));
                    return Optional.of(account);
                });
    }
    @Test
    void adminCanScanOwnFace() throws Exception {
        when(attendanceService.scanCurrentStaff(
                "admin01",
                "aGVsbG8="
        )).thenReturn(new StaffFaceAttendanceTransactionService.AttendanceScanResult(
                "CHECKED_IN",
                LocalDate.of(2026, 11, 14),
                LocalDateTime.of(2026, 11, 14, 9, 0),
                null
        ));
        mockMvc.perform(post("/api/admin/face/attendance/scan")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "imageBase64": "aGVsbG8="
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.action").value("CHECKED_IN"))
                .andExpect(jsonPath("$.attendanceDate")
                        .value("2026-11-14"))
                .andExpect(jsonPath("$.checkOutAt").doesNotExist());
        verify(attendanceService).scanCurrentStaff(
                "admin01",
                "aGVsbG8="
        );
    }
    @Test
    @WithMockUser(username = "teacher01", roles = "TEACHER")
    void teacherCanScanOwnFace() throws Exception {
        when(attendanceService.scanCurrentStaff(
                "teacher01",
                "aGVsbG8="
        )).thenReturn(new StaffFaceAttendanceTransactionService.AttendanceScanResult(
                "CHECKED_OUT",
                LocalDate.of(2026, 11, 14),
                LocalDateTime.of(2026, 11, 14, 9, 0),
                LocalDateTime.of(2026, 11, 14, 17, 0)
        ));
        mockMvc.perform(post("/api/teacher/face/attendance/scan")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "imageBase64": "aGVsbG8="
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.action").value("CHECKED_OUT"));
        verify(attendanceService).scanCurrentStaff(
                "teacher01",
                "aGVsbG8="
        );
    }
    @Test
    void adminCannotUseTeacherAttendanceEndpoint() throws Exception {
        mockMvc.perform(post("/api/teacher/face/attendance/scan")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "imageBase64": "aGVsbG8="
                                }
                                """))
                .andExpect(status().isForbidden());
    }
    @Test
    void scanRejectsBlankImage() throws Exception {
        mockMvc.perform(post("/api/admin/face/attendance/scan")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "imageBase64": " "
                                }
                                """))
                .andExpect(status().isBadRequest());
    }
    @Test
    @WithMockUser(username = "teacher01", roles = "TEACHER")
    void teacherCannotUseAdminAttendanceEndpoint() throws Exception {
        mockMvc.perform(post("/api/admin/face/attendance/scan")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "imageBase64": "aGVsbG8="
                                }
                                """))
                .andExpect(status().isForbidden());
    }
    @Test
    @WithMockUser(username = "student01", roles = "STUDENT")
    void studentCannotUseEitherStaffAttendanceEndpoint() throws Exception {
        mockMvc.perform(post("/api/admin/face/attendance/scan")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "imageBase64": "aGVsbG8="
                                }
                                """))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/teacher/face/attendance/scan")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "imageBase64": "aGVsbG8="
                                }
                                """))
                .andExpect(status().isForbidden());
    }
    @Test
    void attendanceScanRejectsRequestWithoutCsrfToken() throws Exception {
        mockMvc.perform(post("/api/admin/face/attendance/scan")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "imageBase64": "aGVsbG8="
                                }
                                """))
                .andExpect(status().isForbidden());
    }
    @Test
    @WithMockUser(username = "must-change", roles = "ADMIN")
    void passwordChangeRequiredAccountCannotScanFace() throws Exception {
        mockMvc.perform(post("/api/admin/face/attendance/scan")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "imageBase64": "aGVsbG8="
                                }
                                """))
                .andExpect(status().isForbidden());
    }}
