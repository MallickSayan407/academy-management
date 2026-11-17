package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.AcademicGroupSubjectRequestDTO;
import com.subrata.studentmanagement.dto.AcademicGroupSubjectResponseDTO;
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
@WebMvcTest(AdminAcademicGroupSubjectController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@WithMockUser(username = "admin01", roles = "ADMIN")
class AdminAcademicGroupSubjectControllerTest {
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
    void adminShouldAssignSubjectToAcademicGroup() throws Exception {
        when(subjectManagementService.assignSubjectToAcademicGroup(
                any(AcademicGroupSubjectRequestDTO.class)))
                .thenReturn(new AcademicGroupSubjectResponseDTO(
                        10L, 20L, "CSE", 2,
                        1L, "CS101", "Programming Fundamentals",
                        4L, "Test Teacher", true, null, null));
        mockMvc.perform(post("/api/admin/academic-group-subjects")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "academicGroupId": 20,
                                  "subjectId": 1,
                                  "teacherId": 4
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.academicGroupId").value(20))
                .andExpect(jsonPath("$.subjectCode").value("CS101"))
                .andExpect(jsonPath("$.teacherId").value(4));
        verify(subjectManagementService).assignSubjectToAcademicGroup(
                any(AcademicGroupSubjectRequestDTO.class));
    }
    @Test
    void missingAcademicGroupIdShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/api/admin/academic-group-subjects")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "subjectId": 1,
                                  "teacherId": 4
                                }
                                """))
                .andExpect(status().isBadRequest());
    }
    @Test
    @WithMockUser(username = "teacher01", roles = "TEACHER")
    void teacherShouldNotManageGroupSubjectAssignments() throws Exception {
        mockMvc.perform(get("/api/admin/academic-group-subjects/academic-group/20"))
                .andExpect(status().isForbidden());
    }
    @Test
    @WithMockUser(username = "student01", roles = "STUDENT")
    void studentShouldNotManageGroupSubjectAssignments() throws Exception {
        mockMvc.perform(get("/api/admin/academic-group-subjects/academic-group/20"))
                .andExpect(status().isForbidden());
    }
}