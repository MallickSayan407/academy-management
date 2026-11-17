package com.subrata.studentmanagement.controller;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.subrata.studentmanagement.dto.StudentAcademicProgressionRequestDTO;
import com.subrata.studentmanagement.dto.StudentAcademicProgressionResponseDTO;
import com.subrata.studentmanagement.dto.StudentAcademicProgressionUpdateDTO;
import com.subrata.studentmanagement.entity.AcademicProgressionResult;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.GlobalExceptionHandler;
import com.subrata.studentmanagement.exception.StudentAcademicProgressionAlreadyExistsException;
import com.subrata.studentmanagement.exception.StudentEnrollmentNotCompletedException;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import com.subrata.studentmanagement.security.CustomUserDetailsService;
import com.subrata.studentmanagement.security.SecurityConfig;
import com.subrata.studentmanagement.service.StudentAcademicProgressionService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
@WebMvcTest(AdminStudentAcademicProgressionController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@WithMockUser(username = "admin01", roles = "ADMIN")
class AdminStudentAcademicProgressionControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @MockitoBean
    private StudentAcademicProgressionService progressionService;
    @MockitoBean
    private UserAccountRepository userAccountRepository;
    @MockitoBean
    private AuthenticationManager authenticationManager;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;
        @BeforeEach
    void configureAuthenticatedTestAccount() {
        lenient()
                .when(userAccountRepository.findByLoginId(any(String.class)))
                .thenAnswer(invocation -> {
                    String loginId = invocation.getArgument(0);
                    UserAccount account = new UserAccount(
                            loginId,
                            "encoded-test-password",
                            Role.ADMIN
                    );
                    account.setEnabled(true);
                    account.setPasswordChangeRequired(false);
                    return Optional.of(account);
                });
    }private StudentAcademicProgressionResponseDTO response() {
        return new StudentAcademicProgressionResponseDTO(
                1L,
                10L,
                100L,
                "Subrata Mallick",
                "subrata@example.com",
                5L,
                "CSE",
                "Computer Science and Engineering",
                1,
                "Semester 1",
                LocalDate.of(2026, 1, 10),
                AcademicProgressionResult.PROMOTED,
                LocalDate.of(2026, 5, 20),
                "Passed all required subjects",
                LocalDateTime.of(2026, 5, 20, 10, 0),
                LocalDateTime.of(2026, 5, 20, 10, 0)
        );
    }
    @Test
    void recordProgression_shouldReturnCreated() throws Exception {
        StudentAcademicProgressionRequestDTO request =
                new StudentAcademicProgressionRequestDTO(
                        10L,
                        AcademicProgressionResult.PROMOTED,
                        LocalDate.of(2026, 5, 20),
                        "Passed all required subjects"
                );
        when(progressionService.recordProgression(any()))
                .thenReturn(response());
        mockMvc.perform(post("/api/admin/student-progressions")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.enrollmentId").value(10))
                .andExpect(jsonPath("$.result").value("PROMOTED"));
    }
    @Test
    void recordProgression_shouldRejectMissingEnrollmentId() throws Exception {
        String request = """
                {
                    "result": "PROMOTED",
                    "resultDate": "2026-05-20",
                    "remarks": "Passed"
                }
                """;
        mockMvc.perform(post("/api/admin/student-progressions")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());
    }
    @Test
    void recordProgression_shouldRejectMissingResult() throws Exception {
        String request = """
                {
                    "enrollmentId": 10,
                    "resultDate": "2026-05-20"
                }
                """;
        mockMvc.perform(post("/api/admin/student-progressions")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());
    }
    @Test
    void recordProgression_shouldReturnConflictForDuplicateProgression() throws Exception {
        StudentAcademicProgressionRequestDTO request =
                new StudentAcademicProgressionRequestDTO(
                        10L, AcademicProgressionResult.PROMOTED,
                        LocalDate.of(2026, 5, 20), null
                );
        when(progressionService.recordProgression(any()))
                .thenThrow(new StudentAcademicProgressionAlreadyExistsException(
                        "A progression record already exists for this enrollment"
                ));
        mockMvc.perform(post("/api/admin/student-progressions")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());
    }
    @Test
    void recordProgression_shouldReturnConflictForIncompleteEnrollment() throws Exception {
        StudentAcademicProgressionRequestDTO request =
                new StudentAcademicProgressionRequestDTO(
                        10L, AcademicProgressionResult.PROMOTED,
                        LocalDate.of(2026, 5, 20), null
                );
        when(progressionService.recordProgression(any()))
                .thenThrow(new StudentEnrollmentNotCompletedException(
                        "Only completed enrollments can receive progression results"
                ));
        mockMvc.perform(post("/api/admin/student-progressions")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());
    }
    @Test
    void getProgressionById_shouldReturnProgression() throws Exception {
        when(progressionService.getProgressionById(1L))
                .thenReturn(response());
        mockMvc.perform(get("/api/admin/student-progressions/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.studentName").value("Subrata Mallick"));
    }
    @Test
    void getProgressionByEnrollmentId_shouldReturnProgression() throws Exception {
        when(progressionService.getProgressionByEnrollmentId(10L))
                .thenReturn(response());
        mockMvc.perform(get("/api/admin/student-progressions/enrollment/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enrollmentId").value(10))
                .andExpect(jsonPath("$.result").value("PROMOTED"));
    }
    @Test
    void getStudentProgressionHistory_shouldReturnHistory() throws Exception {
        when(progressionService.getStudentProgressionHistory(100L))
                .thenReturn(List.of(response()));
        mockMvc.perform(get("/api/admin/student-progressions/student/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].studentId").value(100));
    }
    @Test
    void updateProgression_shouldReturnUpdatedProgression() throws Exception {
        StudentAcademicProgressionUpdateDTO request =
                new StudentAcademicProgressionUpdateDTO(
                        AcademicProgressionResult.REPEAT,
                        LocalDate.of(2026, 5, 25),
                        "Result corrected after review"
                );
        StudentAcademicProgressionResponseDTO updated =
                new StudentAcademicProgressionResponseDTO(
                        1L, 10L, 100L, "Subrata Mallick",
                        "subrata@example.com", 5L, "CSE",
                        "Computer Science and Engineering", 1, "Semester 1",
                        LocalDate.of(2026, 1, 10),
                        AcademicProgressionResult.REPEAT,
                        LocalDate.of(2026, 5, 25),
                        "Result corrected after review",
                        LocalDateTime.of(2026, 5, 20, 10, 0),
                        LocalDateTime.of(2026, 5, 25, 10, 0)
                );
        when(progressionService.updateProgression(eq(1L), any()))
                .thenReturn(updated);
        mockMvc.perform(put("/api/admin/student-progressions/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("REPEAT"))
                .andExpect(jsonPath("$.remarks").value("Result corrected after review"));
    }
    @Test
    void updateProgression_shouldRejectMissingResult() throws Exception {
        String request = """
                {
                    "resultDate": "2026-05-25",
                    "remarks": "Correction"
                }
                """;
        mockMvc.perform(put("/api/admin/student-progressions/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());
    }
    @Test
    void recordProgression_shouldRejectInvalidEnumValue() throws Exception {
        String request = """
                {
                    "enrollmentId": 10,
                    "result": "PASSED",
                    "resultDate": "2026-05-20"
                }
                """;
        mockMvc.perform(post("/api/admin/student-progressions")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());
    }    @Test
    @WithMockUser(username = "teacher01", roles = "TEACHER")
    void teacher_shouldBeForbidden() throws Exception {
        mockMvc.perform(get("/api/admin/student-progressions/1"))
                .andExpect(status().isForbidden());
    }
    @Test
    @WithMockUser(username = "student01", roles = "STUDENT")
    void student_shouldBeForbidden() throws Exception {
        mockMvc.perform(get("/api/admin/student-progressions/1"))
                .andExpect(status().isForbidden());
    }
}