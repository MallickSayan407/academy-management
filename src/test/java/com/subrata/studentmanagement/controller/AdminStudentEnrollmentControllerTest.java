package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.StudentEnrollmentRequestDTO;
import com.subrata.studentmanagement.dto.StudentEnrollmentResponseDTO;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.StudentEnrollmentStatus;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.GlobalExceptionHandler;
import com.subrata.studentmanagement.exception.StudentAlreadyEnrolledException;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import com.subrata.studentmanagement.security.CustomUserDetailsService;
import com.subrata.studentmanagement.security.SecurityConfig;
import com.subrata.studentmanagement.service.StudentEnrollmentService;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
@WebMvcTest(AdminStudentEnrollmentController.class)
@Import({
        SecurityConfig.class,
        GlobalExceptionHandler.class
})
@WithMockUser(username = "admin01", roles = "ADMIN")
class AdminStudentEnrollmentControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private StudentEnrollmentService enrollmentService;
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
    }
    private StudentEnrollmentResponseDTO sampleEnrollment() {
        return new StudentEnrollmentResponseDTO(
                1L,
                10L,
                "Test Student",
                "student@example.com",
                20L,
                "CSE",
                "Computer Science and Engineering",
                1,
                "Semester 1",
                LocalDate.of(2026, 7, 1),
                StudentEnrollmentStatus.ACTIVE,
                LocalDateTime.of(2026, 7, 1, 10, 0)
        );
    }
    // ============================================================
    // CREATE ENROLLMENT
    // ============================================================
    @Test
    void adminShouldCreateEnrollmentSuccessfully() throws Exception {
        when(enrollmentService.createEnrollment(
                new StudentEnrollmentRequestDTO(
                        10L,
                        20L,
                        LocalDate.of(2026, 7, 1)
                )
        )).thenReturn(sampleEnrollment());
        mockMvc.perform(post("/api/admin/student-enrollments")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "studentId": 10,
                                  "academicGroupId": 20,
                                  "enrollmentDate": "2026-07-01"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.studentId").value(10))
                .andExpect(jsonPath("$.academicGroupId").value(20))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.departmentCode").value("CSE"));
        verify(enrollmentService).createEnrollment(
                new StudentEnrollmentRequestDTO(
                        10L,
                        20L,
                        LocalDate.of(2026, 7, 1)
                )
        );
    }
    @Test
    void missingStudentIdShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/api/admin/student-enrollments")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "academicGroupId": 20,
                                  "enrollmentDate": "2026-07-01"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }
    @Test
    void nonPositiveAcademicGroupIdShouldReturnBadRequest()
            throws Exception {
        mockMvc.perform(post("/api/admin/student-enrollments")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "studentId": 10,
                                  "academicGroupId": 0,
                                  "enrollmentDate": "2026-07-01"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }
    @Test
    void duplicateActiveEnrollmentShouldReturnConflict()
            throws Exception {
        when(enrollmentService.createEnrollment(
                any(StudentEnrollmentRequestDTO.class)
        )).thenThrow(new StudentAlreadyEnrolledException(
                "Student already has an active enrollment"
        ));
        mockMvc.perform(post("/api/admin/student-enrollments")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "studentId": 10,
                                  "academicGroupId": 20,
                                  "enrollmentDate": "2026-07-01"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Student already has an active enrollment"));
    }
    // ============================================================
    // GET ENROLLMENT
    // ============================================================
    @Test
    void adminShouldGetEnrollmentById() throws Exception {
        when(enrollmentService.getEnrollmentById(1L))
                .thenReturn(sampleEnrollment());
        mockMvc.perform(get("/api/admin/student-enrollments/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.studentName").value("Test Student"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        verify(enrollmentService).getEnrollmentById(1L);
    }
    @Test
    void adminShouldGetStudentEnrollmentHistory() throws Exception {
        when(enrollmentService.getStudentEnrollmentHistory(10L))
                .thenReturn(List.of(sampleEnrollment()));
        mockMvc.perform(get(
                        "/api/admin/student-enrollments/student/10"
                ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentId").value(10))
                .andExpect(jsonPath("$[0].status").value("ACTIVE"));
        verify(enrollmentService).getStudentEnrollmentHistory(10L);
    }
    @Test
    void adminShouldGetAcademicGroupEnrollments() throws Exception {
        when(enrollmentService.getGroupEnrollments(20L))
                .thenReturn(List.of(sampleEnrollment()));
        mockMvc.perform(get(
                        "/api/admin/student-enrollments/academic-group/20"
                ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].academicGroupId").value(20));
        verify(enrollmentService).getGroupEnrollments(20L);
    }
    // ============================================================
    // UPDATE ENROLLMENT STATUS
    // ============================================================
    @Test
    void adminShouldCompleteEnrollment() throws Exception {
        StudentEnrollmentResponseDTO completed =
                new StudentEnrollmentResponseDTO(
                        1L,
                        10L,
                        "Test Student",
                        "student@example.com",
                        20L,
                        "CSE",
                        "Computer Science and Engineering",
                        1,
                        "Semester 1",
                        LocalDate.of(2026, 7, 1),
                        StudentEnrollmentStatus.COMPLETED,
                        LocalDateTime.of(2026, 7, 1, 10, 0)
                );
        when(enrollmentService.updateEnrollmentStatus(
                1L,
                StudentEnrollmentStatus.COMPLETED
        )).thenReturn(completed);
        mockMvc.perform(patch(
                        "/api/admin/student-enrollments/1/status"
                )
                        .with(csrf())
                        .param("status", "COMPLETED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
        verify(enrollmentService).updateEnrollmentStatus(
                1L,
                StudentEnrollmentStatus.COMPLETED
        );
    }
    @Test
    void adminShouldWithdrawEnrollment() throws Exception {
        when(enrollmentService.updateEnrollmentStatus(
                1L,
                StudentEnrollmentStatus.WITHDRAWN
        )).thenReturn(sampleEnrollment());
        mockMvc.perform(patch(
                        "/api/admin/student-enrollments/1/status"
                )
                        .with(csrf())
                        .param("status", "WITHDRAWN"))
                .andExpect(status().isOk());
        verify(enrollmentService).updateEnrollmentStatus(
                1L,
                StudentEnrollmentStatus.WITHDRAWN
        );
    }
    @Test
    void invalidEnrollmentStatusShouldReturnBadRequest()
            throws Exception {
        mockMvc.perform(patch(
                        "/api/admin/student-enrollments/1/status"
                )
                        .with(csrf())
                        .param("status", "INVALID"))
                .andExpect(status().isBadRequest());
    }
    // ============================================================
    // ROLE-BASED ACCESS
    // ============================================================
    @Test
    @WithMockUser(username = "teacher01", roles = "TEACHER")
    void teacherShouldNotAccessEnrollmentAdministration()
            throws Exception {
        mockMvc.perform(get("/api/admin/student-enrollments/1"))
                .andExpect(status().isForbidden());
    }
    @Test
    @WithMockUser(username = "student01", roles = "STUDENT")
    void studentShouldNotAccessEnrollmentAdministration()
            throws Exception {
        mockMvc.perform(get("/api/admin/student-enrollments/1"))
                .andExpect(status().isForbidden());
    }
}