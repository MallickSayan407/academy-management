package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.TeacherResponseDTO;
import com.subrata.studentmanagement.exception.AccountRoleException;
import com.subrata.studentmanagement.exception.GlobalExceptionHandler;
import com.subrata.studentmanagement.exception.TeacherNotFoundException;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import com.subrata.studentmanagement.security.CustomUserDetailsService;
import com.subrata.studentmanagement.security.SecurityConfig;
import com.subrata.studentmanagement.service.TeacherAccountService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.time.LocalDate;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
@WebMvcTest(TeacherProfileController.class)
@Import({
        SecurityConfig.class,
        GlobalExceptionHandler.class
})
class TeacherProfileControllerTest {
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
                                    com.subrata.studentmanagement.entity.Role.TEACHER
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
    @WithMockUser(username = "teacher01", roles = "TEACHER")
    void teacherShouldRetrieveOwnLinkedProfile() throws Exception {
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
        when(teacherAccountService.getCurrentTeacherProfile("teacher01"))
                .thenReturn(response);
        mockMvc.perform(get("/api/teacher/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Test Teacher"))
                .andExpect(jsonPath("$.email").value("teacher@example.com"))
                .andExpect(jsonPath("$.subject").value("Mathematics"))
                .andExpect(jsonPath("$.department").value("Science"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(header().string(
                        "Cache-Control",
                        "no-store"
                ));
        verify(teacherAccountService)
                .getCurrentTeacherProfile("teacher01");
    }
    @Test
    @WithMockUser(username = "student01", roles = "STUDENT")
    void studentShouldNotAccessTeacherProfileEndpoint() throws Exception {
        mockMvc.perform(get("/api/teacher/me"))
                .andExpect(status().isForbidden());
        verify(teacherAccountService, never())
                .getCurrentTeacherProfile(anyString());
    }
    @Test
    @WithMockUser(username = "admin01", roles = "ADMIN")
    void adminShouldNotAccessTeacherProfileEndpoint() throws Exception {
        mockMvc.perform(get("/api/teacher/me"))
                .andExpect(status().isForbidden());
        verify(teacherAccountService, never())
                .getCurrentTeacherProfile(anyString());
    }
    @Test
    @WithMockUser(username = "teacher01", roles = "TEACHER")
    void teacherWithoutLinkedProfileShouldReceiveNotFound() throws Exception {
        when(teacherAccountService.getCurrentTeacherProfile("teacher01"))
                .thenThrow(new TeacherNotFoundException(
                        "No teacher profile is linked to this account"
                ));
        mockMvc.perform(get("/api/teacher/me"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("No teacher profile is linked to this account"));
    }
    @Test
    @WithMockUser(username = "teacher01", roles = "TEACHER")
    void inactiveTeacherShouldReceiveForbidden() throws Exception {
        when(teacherAccountService.getCurrentTeacherProfile("teacher01"))
                .thenThrow(new AccountRoleException(
                        "Inactive teachers cannot access their profile"
                ));
        mockMvc.perform(get("/api/teacher/me"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message")
                        .value("Inactive teachers cannot access their profile"));
    }
}