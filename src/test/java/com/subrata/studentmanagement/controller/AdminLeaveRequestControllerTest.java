package com.subrata.studentmanagement.controller;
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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
@WebMvcTest(AdminLeaveRequestController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@WithMockUser(username = "admin01", roles = "ADMIN")
class AdminLeaveRequestControllerTest {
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
                            loginId, "encoded-test-password", Role.ADMIN);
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
    void adminShouldGetAllLeaveRequestsReadOnly() throws Exception {
        when(leaveManagementService.getAllLeaveRequests())
                .thenReturn(List.of(sampleResponse()));
        mockMvc.perform(get("/api/admin/leave-requests"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(101))
                .andExpect(jsonPath("$[0].studentName").value("Test Student"))
                .andExpect(jsonPath("$[0].status").value("PENDING"));
        verify(leaveManagementService).getAllLeaveRequests();
    }
    @Test
    void adminShouldGetLeaveRequestById() throws Exception {
        when(leaveManagementService.getLeaveRequestById(101L))
                .thenReturn(sampleResponse());
        mockMvc.perform(get("/api/admin/leave-requests/101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(101))
                .andExpect(jsonPath("$.departmentCode").value("CSE"));
        verify(leaveManagementService).getLeaveRequestById(101L);
    }
    @Test
    void adminShouldNotBeAbleToCreateLeaveRequests() throws Exception {
        mockMvc.perform(post("/api/admin/leave-requests").with(csrf()))
                .andExpect(status().isMethodNotAllowed());
        verifyNoInteractions(leaveManagementService);
    }
    @Test
    void adminShouldNotBeAbleToReviewLeaveRequests() throws Exception {
        mockMvc.perform(patch("/api/admin/leave-requests/101/review").with(csrf()))
                .andExpect(status().isNotFound());
        verifyNoInteractions(leaveManagementService);
    }
    @Test
    void adminShouldNotBeAbleToDeleteLeaveRequests() throws Exception {
        mockMvc.perform(delete("/api/admin/leave-requests/101").with(csrf()))
                .andExpect(status().isMethodNotAllowed());
        verifyNoInteractions(leaveManagementService);
    }
    @Test
    @WithMockUser(username = "teacher01", roles = "TEACHER")
    void teacherShouldNotAccessInstitutionWideAdminLeaveRequests()
            throws Exception {
        mockMvc.perform(get("/api/admin/leave-requests"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(leaveManagementService);
    }
    @Test
    @WithMockUser(username = "student01", roles = "STUDENT")
    void studentShouldNotAccessAdminLeaveRequests() throws Exception {
        mockMvc.perform(get("/api/admin/leave-requests/101"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(leaveManagementService);
    }
}