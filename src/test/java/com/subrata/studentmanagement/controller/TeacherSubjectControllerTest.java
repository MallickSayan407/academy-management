package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.AcademicGroupSubjectResponseDTO;
import com.subrata.studentmanagement.dto.TeacherResponseDTO;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.GlobalExceptionHandler;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import com.subrata.studentmanagement.security.CustomUserDetailsService;
import com.subrata.studentmanagement.security.SecurityConfig;
import com.subrata.studentmanagement.service.SubjectManagementService;
import com.subrata.studentmanagement.service.TeacherAccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import java.util.Optional;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@WebMvcTest(TeacherSubjectController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class TeacherSubjectControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private TeacherAccountService teacherAccountService;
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
                            loginId, "encoded-test-password", Role.TEACHER);
                    account.setEnabled(true);
                    account.setPasswordChangeRequired(false);
                    return Optional.of(account);
                });
    }
    @Test
    @WithMockUser(username = "teacher01", roles = "TEACHER")
    void teacherShouldRetrieveOwnSubjectAssignments() throws Exception {
        when(teacherAccountService.getCurrentTeacherProfile("teacher01"))
                .thenReturn(new TeacherResponseDTO(
                        4L, "Test Teacher", "teacher@example.com",
                        "9876543210", "Mathematics", "M.Sc.",
                        null, "CSE", true));
        when(subjectManagementService.getTeacherSubjectAssignments(4L))
                .thenReturn(List.of(new AcademicGroupSubjectResponseDTO(
                        10L, 20L, "CSE", 2,
                        1L, "CS101", "Programming Fundamentals",
                        4L, "Test Teacher", true, null, null)));
        mockMvc.perform(get("/api/teacher/subjects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].subjectCode").value("CS101"))
                .andExpect(header().string("Cache-Control", "no-store"));
        verify(teacherAccountService).getCurrentTeacherProfile("teacher01");
        verify(subjectManagementService).getTeacherSubjectAssignments(4L);
    }
    @Test
    @WithMockUser(username = "student01", roles = "STUDENT")
    void studentShouldNotAccessTeacherSubjects() throws Exception {
        mockMvc.perform(get("/api/teacher/subjects"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(teacherAccountService, subjectManagementService);
    }
    @Test
    @WithMockUser(username = "admin01", roles = "ADMIN")
    void adminShouldNotAccessTeacherSubjects() throws Exception {
        mockMvc.perform(get("/api/teacher/subjects"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(teacherAccountService, subjectManagementService);
    }
}