package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.AssignmentResponseDTO;
import com.subrata.studentmanagement.dto.AssignmentSubmissionRequestDTO;
import com.subrata.studentmanagement.dto.AssignmentSubmissionResponseDTO;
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
@WebMvcTest(StudentAssignmentController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class StudentAssignmentControllerTest {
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
                            loginId, "encoded-test-password", Role.STUDENT);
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
        response.setStatus(com.subrata.studentmanagement.entity.AssignmentStatus.PUBLISHED);
        return response;
    }
    private AssignmentSubmissionResponseDTO sampleSubmission() {
        AssignmentSubmissionResponseDTO response =
                new AssignmentSubmissionResponseDTO();
        response.setId(2L);
        response.setAssignmentId(1L);
        response.setStudentEnrollmentId(7L);
        response.setAttempts(List.of());
        return response;
    }
    @Test
    @WithMockUser(username = "student01", roles = "STUDENT")
    void studentShouldRetrievePublishedAssignments() throws Exception {
        when(assignmentManagementService.getCurrentStudentAssignments("student01"))
                .thenReturn(List.of(sampleAssignment()));
        mockMvc.perform(get("/api/student/assignments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Java Basics"))
                .andExpect(jsonPath("$[0].status").value("PUBLISHED"))
                .andExpect(header().string("Cache-Control", "no-store"));
        verify(assignmentManagementService)
                .getCurrentStudentAssignments("student01");
    }
    @Test
    @WithMockUser(username = "student01", roles = "STUDENT")
    void studentShouldSubmitAssignmentUsingAuthenticatedLogin() throws Exception {
        when(assignmentManagementService.submitAssignment(
                any(String.class), any(Long.class),
                any(AssignmentSubmissionRequestDTO.class)))
                .thenReturn(sampleSubmission());
        mockMvc.perform(post("/api/student/assignments/1/submissions")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "submissionText": "My completed Java assignment",
                                  "attachmentReference": "submissions/java-assignment.pdf"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.assignmentId").value(1))
                .andExpect(header().string("Cache-Control", "no-store"));
        verify(assignmentManagementService).submitAssignment(
                eq("student01"), eq(1L),
                any(AssignmentSubmissionRequestDTO.class));
    }
    @Test
    @WithMockUser(username = "student01", roles = "STUDENT")
    void studentShouldRetrieveOwnSubmission() throws Exception {
        when(assignmentManagementService.getCurrentStudentSubmission(
                "student01", 1L))
                .thenReturn(sampleSubmission());
        mockMvc.perform(get("/api/student/assignments/1/submissions/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignmentId").value(1))
                .andExpect(header().string("Cache-Control", "no-store"));
        verify(assignmentManagementService)
                .getCurrentStudentSubmission("student01", 1L);
    }
    @Test
    @WithMockUser(username = "teacher01", roles = "TEACHER")
    void teacherShouldNotAccessStudentAssignments() throws Exception {
        mockMvc.perform(get("/api/student/assignments"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(assignmentManagementService);
    }
    @Test
    @WithMockUser(username = "admin01", roles = "ADMIN")
    void adminShouldNotAccessStudentAssignments() throws Exception {
        mockMvc.perform(get("/api/student/assignments"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(assignmentManagementService);
    }
}