package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.SubjectRequestDTO;
import com.subrata.studentmanagement.dto.SubjectResponseDTO;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.GlobalExceptionHandler;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import com.subrata.studentmanagement.security.CustomUserDetailsService;
import com.subrata.studentmanagement.security.SecurityConfig;
import com.subrata.studentmanagement.service.SubjectManagementService;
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
import java.util.Optional;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@WebMvcTest(AdminSubjectController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@WithMockUser(username = "admin01", roles = "ADMIN")
class AdminSubjectControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private SubjectManagementService subjectManagementService;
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
    @Test
    void adminShouldCreateSubjectSuccessfully() throws Exception {
        when(subjectManagementService.createSubject(any(SubjectRequestDTO.class)))
                .thenReturn(new SubjectResponseDTO(
                        1L, "CS101", "Programming Fundamentals",
                        "Introduction to programming", true, null, null));
        mockMvc.perform(post("/api/admin/subjects")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "subjectCode": "CS101",
                                  "subjectName": "Programming Fundamentals",
                                  "description": "Introduction to programming"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.subjectCode").value("CS101"))
                .andExpect(jsonPath("$.active").value(true));
        verify(subjectManagementService).createSubject(any(SubjectRequestDTO.class));
    }
    @Test
    void blankSubjectCodeShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/api/admin/subjects")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "subjectCode": " ",
                                  "subjectName": "Programming Fundamentals"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }
    @Test
    void adminShouldRetrieveActiveSubjects() throws Exception {
        when(subjectManagementService.getActiveSubjects())
                .thenReturn(java.util.List.of(new SubjectResponseDTO(
                        1L, "CS101", "Programming Fundamentals",
                        null, true, null, null)));
        mockMvc.perform(get("/api/admin/subjects/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].subjectCode").value("CS101"));
        verify(subjectManagementService).getActiveSubjects();
    }
    @Test
    @WithMockUser(username = "teacher01", roles = "TEACHER")
    void teacherShouldNotAccessSubjectAdministration() throws Exception {
        mockMvc.perform(get("/api/admin/subjects"))
                .andExpect(status().isForbidden());
    }
    @Test
    @WithMockUser(username = "student01", roles = "STUDENT")
    void studentShouldNotAccessSubjectAdministration() throws Exception {
        mockMvc.perform(get("/api/admin/subjects"))
                .andExpect(status().isForbidden());
    }
}