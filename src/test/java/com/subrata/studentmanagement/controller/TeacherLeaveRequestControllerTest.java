package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.LeaveRequestResponse;
import com.subrata.studentmanagement.dto.ReviewLeaveRequest;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
@WebMvcTest(TeacherLeaveRequestController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@WithMockUser(username = "teacher01", roles = "TEACHER")
class TeacherLeaveRequestControllerTest {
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
                            loginId, "encoded-test-password", Role.TEACHER);
                    account.setEnabled(true);
                    account.setPasswordChangeRequired(false);
                    return Optional.of(account);
                });
    }
    private LeaveRequestResponse sampleResponse(LeaveRequestStatus requestStatus) {
        return new LeaveRequestResponse(
                101L, 11L, "Test Student", 21L, 31L,
                "CSE", "Computer Science", 1, "Semester 1",
                LocalDate.of(2099, 1, 10),
                LocalDate.of(2099, 1, 12),
                "Personal reason", requestStatus,
                requestStatus == LeaveRequestStatus.PENDING ? null : 51L,
                requestStatus == LeaveRequestStatus.PENDING ? null : "Test Teacher",
                requestStatus == LeaveRequestStatus.PENDING ? null
                        : LocalDateTime.of(2026, 11, 13, 11, 0),
                requestStatus == LeaveRequestStatus.REJECTED ? "Please provide details" : null,
                LocalDateTime.of(2026, 11, 13, 10, 0),
                LocalDateTime.of(2026, 11, 13, 11, 0)
        );
    }
    @Test
    void teacherShouldGetAssignedGroupLeaveRequests() throws Exception {
        when(leaveManagementService.getTeacherLeaveRequests("teacher01"))
                .thenReturn(List.of(sampleResponse(LeaveRequestStatus.PENDING)));
        mockMvc.perform(get("/api/teacher/leave-requests"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(101))
                .andExpect(jsonPath("$[0].status").value("PENDING"));
        verify(leaveManagementService).getTeacherLeaveRequests("teacher01");
    }
    @Test
    void teacherShouldApprovePendingLeaveRequest() throws Exception {
        when(leaveManagementService.reviewLeaveRequest(
                eq("teacher01"), eq(101L), any(ReviewLeaveRequest.class)))
                .thenReturn(sampleResponse(LeaveRequestStatus.APPROVED));
        mockMvc.perform(patch("/api/teacher/leave-requests/101/review")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "APPROVED",
                                  "reviewRemarks": "Approved"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.reviewerName").value("Test Teacher"));
        verify(leaveManagementService).reviewLeaveRequest(
                eq("teacher01"), eq(101L), any(ReviewLeaveRequest.class));
    }
    @Test
    void teacherShouldRejectLeaveRequestWithRemarks() throws Exception {
        when(leaveManagementService.reviewLeaveRequest(
                eq("teacher01"), eq(101L), any(ReviewLeaveRequest.class)))
                .thenReturn(sampleResponse(LeaveRequestStatus.REJECTED));
        mockMvc.perform(patch("/api/teacher/leave-requests/101/review")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "REJECTED",
                                  "reviewRemarks": "Please provide details"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.reviewRemarks")
                        .value("Please provide details"));
        verify(leaveManagementService).reviewLeaveRequest(
                eq("teacher01"), eq(101L), any(ReviewLeaveRequest.class));
    }
    @Test
    void reviewRemarksExceedingLimitShouldBeRejected() throws Exception {
        String longRemarks = "x".repeat(1001);
        String requestBody = """
                {
                  "status": "APPROVED",
                  "reviewRemarks": "%s"
                }
                """.formatted(longRemarks);
        mockMvc.perform(patch("/api/teacher/leave-requests/101/review")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(leaveManagementService);
    }
    @Test
    void reviewWithoutCsrfTokenShouldBeRejected() throws Exception {
        mockMvc.perform(patch("/api/teacher/leave-requests/101/review")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "APPROVED"
                                }
                                """))
                .andExpect(status().isForbidden());
        verifyNoInteractions(leaveManagementService);
    }
    @Test
    @WithMockUser(username = "student01", roles = "STUDENT")
    void studentShouldNotAccessTeacherLeaveEndpoints() throws Exception {
        mockMvc.perform(get("/api/teacher/leave-requests"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(leaveManagementService);
    }
    @Test
    @WithMockUser(username = "admin01", roles = "ADMIN")
    void adminShouldNotAccessTeacherReviewEndpoints() throws Exception {
        mockMvc.perform(patch("/api/teacher/leave-requests/101/review")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "APPROVED"
                                }
                                """))
                .andExpect(status().isForbidden());
        verifyNoInteractions(leaveManagementService);
    }
}