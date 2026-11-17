package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.AssignmentRequestDTO;
import com.subrata.studentmanagement.dto.AssignmentResponseDTO;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.GlobalExceptionHandler;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import com.subrata.studentmanagement.security.CustomUserDetailsService;
import com.subrata.studentmanagement.security.SecurityConfig;
import com.subrata.studentmanagement.service.AssignmentManagementService;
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
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@WebMvcTest(AdminAssignmentController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@WithMockUser(username = "admin01", roles = "ADMIN")
class AdminAssignmentControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private AssignmentManagementService assignmentManagementService;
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
    private AssignmentResponseDTO sampleAssignment() {
        AssignmentResponseDTO response = new AssignmentResponseDTO();
        response.setId(1L);
        response.setAcademicGroupId(20L);
        response.setAcademicGroupSubjectId(10L);
        response.setSubjectId(5L);
        response.setSubjectName("Programming Fundamentals");
        response.setTeacherId(4L);
        response.setTeacherName("Test Teacher");
        response.setTitle("Java Basics");
        response.setDueAt(LocalDateTime.of(2026, 12, 1, 23, 59));
        response.setMaxMarks(new BigDecimal("100.00"));
        response.setStatus(com.subrata.studentmanagement.entity.AssignmentStatus.DRAFT);
        return response;
    }
    @Test
    void adminShouldCreateAssignmentSuccessfully() throws Exception {
        when(assignmentManagementService.createAssignment(any(AssignmentRequestDTO.class)))
                .thenReturn(sampleAssignment());
        mockMvc.perform(post("/api/admin/assignments")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "academicGroupSubjectId": 10,
                                  "title": "Java Basics",
                                  "description": "Complete the Java exercises",
                                  "dueAt": "2026-12-01T23:59:00",
                                  "maxMarks": 100.00
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Java Basics"))
                .andExpect(jsonPath("$.academicGroupSubjectId").value(10));
        verify(assignmentManagementService)
                .createAssignment(any(AssignmentRequestDTO.class));
    }
    @Test
    void missingOfferingIdShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/api/admin/assignments")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Java Basics",
                                  "dueAt": "2026-12-01T23:59:00",
                                  "maxMarks": 100.00
                                }
                                """))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(assignmentManagementService);
    }
    @Test
    void adminShouldRetrieveAllAssignments() throws Exception {
        when(assignmentManagementService.getAllAssignments())
                .thenReturn(List.of(sampleAssignment()));
        mockMvc.perform(get("/api/admin/assignments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Java Basics"));
        verify(assignmentManagementService).getAllAssignments();
    }
    @Test
    void supplyingBothGroupAndTeacherFiltersShouldReturnBadRequest() throws Exception {
        mockMvc.perform(get("/api/admin/assignments")
                        .param("academicGroupId", "20")
                        .param("teacherId", "4"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(assignmentManagementService);
    }
    @Test
    @WithMockUser(username = "teacher01", roles = "TEACHER")
    void teacherShouldNotAccessAssignmentAdministration() throws Exception {
        mockMvc.perform(get("/api/admin/assignments"))
                .andExpect(status().isForbidden());
    }
    @Test
    @WithMockUser(username = "student01", roles = "STUDENT")
    void studentShouldNotAccessAssignmentAdministration() throws Exception {
        mockMvc.perform(get("/api/admin/assignments"))
                .andExpect(status().isForbidden());
    }
}