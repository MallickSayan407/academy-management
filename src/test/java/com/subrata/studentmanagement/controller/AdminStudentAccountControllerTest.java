package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.StudentResponseDTO;
import com.subrata.studentmanagement.exception.AccountLinkConflictException;
import com.subrata.studentmanagement.exception.AccountRoleException;
import com.subrata.studentmanagement.exception.GlobalExceptionHandler;
import com.subrata.studentmanagement.exception.UserAccountNotFoundException;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import com.subrata.studentmanagement.security.CustomUserDetailsService;
import com.subrata.studentmanagement.security.SecurityConfig;
import com.subrata.studentmanagement.service.StudentAccountService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
@WebMvcTest(AdminStudentAccountController.class)
@Import({
        SecurityConfig.class,
        GlobalExceptionHandler.class
})
@WithMockUser(username = "admin01", roles = "ADMIN")
class AdminStudentAccountControllerTest {
    @org.junit.jupiter.api.BeforeEach
    void configureAuthenticatedTestAccount() {
        org.mockito.Mockito.lenient()
                .when(userAccountRepository.findByLoginId(
                        org.mockito.ArgumentMatchers.anyString()
                ))
                .thenAnswer(invocation -> {
                    String loginId = invocation.getArgument(0);
                    com.subrata.studentmanagement.entity.UserAccount account =
                            new com.subrata.studentmanagement.entity.UserAccount(
                                    loginId,
                                    "encoded-test-password",
                                    com.subrata.studentmanagement.entity.Role.STUDENT
                            );
                    account.setEnabled(true);
                    account.setPasswordChangeRequired(false);
                    return java.util.Optional.of(account);
                });
    }
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private StudentAccountService studentAccountService;
    @MockitoBean
    private UserAccountRepository userAccountRepository;
    @MockitoBean
    private AuthenticationManager authenticationManager;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;
    @Test
    void adminShouldLinkStudentAccountSuccessfully() throws Exception {
        StudentResponseDTO response = new StudentResponseDTO(
                1L,
                "Test Student",
                "student@example.com",
                "CSE",
                2,
                "9123456789"
        );
        when(studentAccountService.linkStudentAccount("student01", 1L))
                .thenReturn(response);
        mockMvc.perform(post("/api/admin/student-accounts/link")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "loginId": "student01",
                                  "studentId": 1
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Test Student"))
                .andExpect(jsonPath("$.email").value("student@example.com"));
        verify(studentAccountService).linkStudentAccount("student01", 1L);
    }
    @Test
    @WithMockUser(username = "teacher01", roles = "TEACHER")
    void teacherShouldNotLinkStudentAccount() throws Exception {
        mockMvc.perform(post("/api/admin/student-accounts/link")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "loginId": "student01",
                                  "studentId": 1
                                }
                                """))
                .andExpect(status().isForbidden());
    }
    @Test
    @WithMockUser(username = "student01", roles = "STUDENT")
    void studentShouldNotLinkStudentAccount() throws Exception {
        mockMvc.perform(post("/api/admin/student-accounts/link")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "loginId": "student02",
                                  "studentId": 2
                                }
                                """))
                .andExpect(status().isForbidden());
    }
    @Test
    void invalidStudentIdShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/api/admin/student-accounts/link")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "loginId": "student01",
                                  "studentId": -1
                                }
                                """))
                .andExpect(status().isBadRequest());
    }
    @Test
    void missingUserAccountShouldReturnNotFound() throws Exception {
        when(studentAccountService.linkStudentAccount("missing01", 1L))
                .thenThrow(new UserAccountNotFoundException(
                        "User account not found"
                ));
        mockMvc.perform(post("/api/admin/student-accounts/link")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "loginId": "missing01",
                                  "studentId": 1
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("User account not found"));
    }
    @Test
    void existingLinkShouldReturnConflict() throws Exception {
        when(studentAccountService.linkStudentAccount("student01", 1L))
                .thenThrow(new AccountLinkConflictException(
                        "This account is already linked to this student"
                ));
        mockMvc.perform(post("/api/admin/student-accounts/link")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "loginId": "student01",
                                  "studentId": 1
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("This account is already linked to this student"));
    }
    @Test
    void accountWithWrongRoleShouldReturnForbidden() throws Exception {
        when(studentAccountService.linkStudentAccount("teacher01", 1L))
                .thenThrow(new AccountRoleException(
                        "Only STUDENT accounts can be linked to student records"
                ));
        mockMvc.perform(post("/api/admin/student-accounts/link")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "loginId": "teacher01",
                                  "studentId": 1
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message")
                        .value("Only STUDENT accounts can be linked to student records"));
    }
}