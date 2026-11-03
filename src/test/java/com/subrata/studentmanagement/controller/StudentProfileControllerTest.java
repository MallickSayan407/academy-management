package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.StudentResponseDTO;
import com.subrata.studentmanagement.exception.GlobalExceptionHandler;
import com.subrata.studentmanagement.exception.StudentNotFoundException;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import com.subrata.studentmanagement.security.CustomUserDetailsService;
import com.subrata.studentmanagement.security.SecurityConfig;
import com.subrata.studentmanagement.service.StudentAccountService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.anyString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
@WebMvcTest(StudentProfileController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class StudentProfileControllerTest {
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
    @WithMockUser(username = "student01", roles = "STUDENT")
    void studentShouldRetrieveOwnLinkedProfile() throws Exception {
        StudentResponseDTO response = new StudentResponseDTO(
                1L,
                "Test Student",
                "student@example.com",
                "CSE",
                2,
                "9123456789"
        );
        when(studentAccountService.getCurrentStudentProfile("student01"))
                .thenReturn(response);
        mockMvc.perform(get("/api/student/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Test Student"))
                .andExpect(jsonPath("$.email").value("student@example.com"))
                .andExpect(jsonPath("$.department").value("CSE"));
        verify(studentAccountService)
                .getCurrentStudentProfile("student01");
    }
    @Test
    @WithMockUser(username = "teacher01", roles = "TEACHER")
    void teacherShouldNotAccessStudentProfileEndpoint() throws Exception {
        mockMvc.perform(get("/api/student/me"))
                .andExpect(status().isForbidden());
        verify(studentAccountService, never())
                .getCurrentStudentProfile(anyString());
    }
    @Test
    @WithMockUser(username = "admin01", roles = "ADMIN")
    void adminShouldNotAccessStudentProfileEndpoint() throws Exception {
        mockMvc.perform(get("/api/student/me"))
                .andExpect(status().isForbidden());
        verify(studentAccountService, never())
                .getCurrentStudentProfile(anyString());
    }
    @Test
    @WithMockUser(username = "student01", roles = "STUDENT")
    void studentWithoutLinkedProfileShouldReceiveNotFound() throws Exception {
        when(studentAccountService.getCurrentStudentProfile("student01"))
                .thenThrow(new StudentNotFoundException(
                        "No student profile is linked to this account"
                ));
        mockMvc.perform(get("/api/student/me"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("No student profile is linked to this account"));
    }
}