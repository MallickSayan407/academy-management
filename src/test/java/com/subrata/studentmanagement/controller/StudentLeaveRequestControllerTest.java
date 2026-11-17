package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.CreateLeaveRequest;
import com.subrata.studentmanagement.dto.LeaveRequestResponse;
import com.subrata.studentmanagement.entity.LeaveRequestStatus;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.GlobalExceptionHandler;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import com.subrata.studentmanagement.security.CustomUserDetailsService;
import com.subrata.studentmanagement.security.SecurityConfig;
import com.subrata.studentmanagement.service.LeaveManagementService;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
@WebMvcTest(StudentLeaveRequestController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@WithMockUser(username = "student01", roles = "STUDENT")
class StudentLeaveRequestControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private LeaveManagementService leaveManagementService;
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
    private LeaveRequestResponse sampleResponse() {
        return new LeaveRequestResponse(
                101L, 11L, "Test Student", 21L, 31L,
                "CSE", "Computer Science", 1, "Semester 1",
                LocalDate.of(2099, 1, 10),
                LocalDate.of(2099, 1, 12),
                "Personal reason", LeaveRequestStatus.PENDING,
                null, null, null, null,
                LocalDateTime.of(2026, 11, 13, 10, 0),
                LocalDateTime.of(2026, 11, 13, 10, 0)
        );
    }
    @Test
    void studentShouldSubmitLeaveRequest() throws Exception {
        when(leaveManagementService.createStudentLeaveRequest(
                eq("student01"), any(CreateLeaveRequest.class)))
                .thenReturn(sampleResponse());
        mockMvc.perform(post("/api/student/leave-requests")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "startDate": "2099-01-10",
                                  "endDate": "2099-01-12",
                                  "reason": "Personal reason"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(101))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.studentId").value(11));
        verify(leaveManagementService).createStudentLeaveRequest(
                eq("student01"), any(CreateLeaveRequest.class));
    }
    @Test
    void studentShouldGetOwnLeaveRequestHistory() throws Exception {
        when(leaveManagementService.getStudentLeaveRequests("student01"))
                .thenReturn(List.of(sampleResponse()));
        mockMvc.perform(get("/api/student/leave-requests"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(101))
                .andExpect(jsonPath("$[0].status").value("PENDING"));
        verify(leaveManagementService).getStudentLeaveRequests("student01");
    }
    @Test
    void studentShouldGetOwnLeaveRequestById() throws Exception {
        when(leaveManagementService.getStudentLeaveRequest("student01", 101L))
                .thenReturn(sampleResponse());
        mockMvc.perform(get("/api/student/leave-requests/101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(101));
        verify(leaveManagementService).getStudentLeaveRequest("student01", 101L);
    }
    @Test
    void studentShouldCancelOwnLeaveRequest() throws Exception {
        LeaveRequestResponse cancelled = new LeaveRequestResponse(
                101L, 11L, "Test Student", 21L, 31L,
                "CSE", "Computer Science", 1, "Semester 1",
                LocalDate.of(2099, 1, 10),
                LocalDate.of(2099, 1, 12),
                "Personal reason", LeaveRequestStatus.CANCELLED,
                null, null, null, null,
                LocalDateTime.of(2026, 11, 13, 10, 0),
                LocalDateTime.of(2026, 11, 13, 10, 5)
        );
        when(leaveManagementService.cancelStudentLeaveRequest("student01", 101L))
                .thenReturn(cancelled);
        mockMvc.perform(patch("/api/student/leave-requests/101/cancel")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        verify(leaveManagementService)
                .cancelStudentLeaveRequest("student01", 101L);
    }
    @Test
    void pastStartDateShouldBeRejectedBeforeCallingService() throws Exception {
        mockMvc.perform(post("/api/student/leave-requests")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "startDate": "2000-01-01",
                                  "endDate": "2000-01-02",
                                  "reason": "Personal reason"
                                }
                                """))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(leaveManagementService);
    }
    @Test
    void blankReasonShouldBeRejectedBeforeCallingService() throws Exception {
        mockMvc.perform(post("/api/student/leave-requests")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "startDate": "2099-01-10",
                                  "endDate": "2099-01-12",
                                  "reason": "   "
                                }
                                """))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(leaveManagementService);
    }
    @Test
    void submissionWithoutCsrfTokenShouldBeRejected() throws Exception {
        mockMvc.perform(post("/api/student/leave-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "startDate": "2099-01-10",
                                  "endDate": "2099-01-12",
                                  "reason": "Personal reason"
                                }
                                """))
                .andExpect(status().isForbidden());
        verifyNoInteractions(leaveManagementService);
    }
    @Test
    @WithMockUser(username = "teacher01", roles = "TEACHER")
    void teacherShouldNotAccessStudentLeaveEndpoints() throws Exception {
        mockMvc.perform(get("/api/student/leave-requests"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(leaveManagementService);
    }
}