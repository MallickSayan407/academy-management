package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.TeacherResponseDTO;
import com.subrata.studentmanagement.exception.AccountLinkConflictException;
import com.subrata.studentmanagement.exception.AccountRoleException;
import com.subrata.studentmanagement.exception.GlobalExceptionHandler;
import com.subrata.studentmanagement.exception.TeacherNotFoundException;
import com.subrata.studentmanagement.exception.UserAccountNotFoundException;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import com.subrata.studentmanagement.security.CustomUserDetailsService;
import com.subrata.studentmanagement.security.SecurityConfig;
import com.subrata.studentmanagement.service.TeacherAccountService;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
@WebMvcTest(AdminTeacherAccountController.class)
@Import({
        SecurityConfig.class,
        GlobalExceptionHandler.class
})
@WithMockUser(username = "admin01", roles = "ADMIN")
class AdminTeacherAccountControllerTest {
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
    private TeacherAccountService teacherAccountService;
    @MockitoBean
    private UserAccountRepository userAccountRepository;
    @MockitoBean
    private AuthenticationManager authenticationManager;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;
    @Test
    void adminShouldLinkTeacherAccountSuccessfully() throws Exception {
        TeacherResponseDTO response = new TeacherResponseDTO(
                1L,
                "Test Teacher",
                "teacher@example.com",
                "9876543210",
                "Mathematics",
                "M.Sc.",
                LocalDate.of(2024, 1, 10),
                "Science",
                true
        );
        when(teacherAccountService.linkTeacherAccount("teacher01", 1L))
                .thenReturn(response);
        mockMvc.perform(post("/api/admin/teacher-accounts/link")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "loginId": "teacher01",
                                  "teacherId": 1
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Test Teacher"))
                .andExpect(jsonPath("$.email").value("teacher@example.com"))
                .andExpect(jsonPath("$.subject").value("Mathematics"))
                .andExpect(jsonPath("$.active").value(true));
        verify(teacherAccountService)
                .linkTeacherAccount("teacher01", 1L);
    }
    @Test
    @WithMockUser(username = "teacher01", roles = "TEACHER")
    void teacherShouldNotLinkTeacherAccount() throws Exception {
        mockMvc.perform(post("/api/admin/teacher-accounts/link")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "loginId": "teacher02",
                                  "teacherId": 2
                                }
                                """))
                .andExpect(status().isForbidden());
    }
    @Test
    @WithMockUser(username = "student01", roles = "STUDENT")
    void studentShouldNotLinkTeacherAccount() throws Exception {
        mockMvc.perform(post("/api/admin/teacher-accounts/link")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "loginId": "teacher02",
                                  "teacherId": 2
                                }
                                """))
                .andExpect(status().isForbidden());
    }
    @Test
    void invalidTeacherIdShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/api/admin/teacher-accounts/link")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "loginId": "teacher01",
                                  "teacherId": -1
                                }
                                """))
                .andExpect(status().isBadRequest());
    }
    @Test
    void missingLoginIdShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/api/admin/teacher-accounts/link")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "teacherId": 1
                                }
                                """))
                .andExpect(status().isBadRequest());
    }
    @Test
    void missingUserAccountShouldReturnNotFound() throws Exception {
        when(teacherAccountService.linkTeacherAccount("missing01", 1L))
                .thenThrow(new UserAccountNotFoundException(
                        "Account not found: missing01"
                ));
        mockMvc.perform(post("/api/admin/teacher-accounts/link")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "loginId": "missing01",
                                  "teacherId": 1
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("Account not found: missing01"));
    }
    @Test
    void missingTeacherShouldReturnNotFound() throws Exception {
        when(teacherAccountService.linkTeacherAccount("teacher01", 999L))
                .thenThrow(new TeacherNotFoundException(
                        "Teacher with ID 999 not found"
                ));
        mockMvc.perform(post("/api/admin/teacher-accounts/link")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "loginId": "teacher01",
                                  "teacherId": 999
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("Teacher with ID 999 not found"));
    }
    @Test
    void existingLinkShouldReturnConflict() throws Exception {
        when(teacherAccountService.linkTeacherAccount("teacher01", 1L))
                .thenThrow(new AccountLinkConflictException(
                        "This account is already linked to a teacher"
                ));
        mockMvc.perform(post("/api/admin/teacher-accounts/link")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "loginId": "teacher01",
                                  "teacherId": 1
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("This account is already linked to a teacher"));
    }
    @Test
    void accountWithWrongRoleShouldReturnForbidden() throws Exception {
        when(teacherAccountService.linkTeacherAccount("student01", 1L))
                .thenThrow(new AccountRoleException(
                        "Only TEACHER accounts can be linked to teachers"
                ));
        mockMvc.perform(post("/api/admin/teacher-accounts/link")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "loginId": "student01",
                                  "teacherId": 1
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message")
                        .value("Only TEACHER accounts can be linked to teachers"));
    }
}