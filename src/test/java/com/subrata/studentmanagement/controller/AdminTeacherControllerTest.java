package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.TeacherRequestDTO;
import com.subrata.studentmanagement.dto.TeacherResponseDTO;
import com.subrata.studentmanagement.exception.GlobalExceptionHandler;
import com.subrata.studentmanagement.security.CustomUserDetailsService;
import com.subrata.studentmanagement.security.SecurityConfig;
import com.subrata.studentmanagement.service.TeacherService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.time.LocalDate;
import java.util.List;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@WebMvcTest(AdminTeacherController.class)
@Import({
        SecurityConfig.class,
        GlobalExceptionHandler.class
})
@WithMockUser(username = "admin01", roles = "ADMIN")
class AdminTeacherControllerTest {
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
    private TeacherService teacherService;
    @MockitoBean
    private com.subrata.studentmanagement.repository.UserAccountRepository
            userAccountRepository;
    @MockitoBean
    private AuthenticationManager authenticationManager;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;
    private TeacherResponseDTO sampleTeacher() {
        return new TeacherResponseDTO(
                1L,
                "Test Teacher",
                "teacher@example.com",
                "9123456789",
                "Mathematics",
                "M.Sc Mathematics",
                LocalDate.of(2024, 1, 10),
                "Science",
                true
        );
    }
    private String validTeacherJson() {
        return """
                {
                    "name": "Test Teacher",
                    "email": "teacher@example.com",
                    "phone": "9123456789",
                    "subject": "Mathematics",
                    "qualification": "M.Sc Mathematics",
                    "joiningDate": "2024-01-10",
                    "department": "Science"
                }
                """;
    }
    @Test
    void adminShouldCreateTeacherSuccessfully() throws Exception {
        TeacherResponseDTO response = sampleTeacher();
        when(teacherService.createTeacher(any(TeacherRequestDTO.class)))
                .thenReturn(response);
        mockMvc.perform(post("/api/admin/teachers")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validTeacherJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Test Teacher"))
                .andExpect(jsonPath("$.email")
                        .value("teacher@example.com"))
                .andExpect(jsonPath("$.subject").value("Mathematics"))
                .andExpect(jsonPath("$.active").value(true));
        verify(teacherService).createTeacher(
                any(TeacherRequestDTO.class)
        );
    }
    @Test
    void adminShouldCreateTeacherWithoutPhoneNumber() throws Exception {
        TeacherResponseDTO response = new TeacherResponseDTO(
                1L,
                "Test Teacher",
                "teacher@example.com",
                null,
                "Mathematics",
                "M.Sc Mathematics",
                LocalDate.of(2024, 1, 10),
                "Science",
                true
        );
        when(teacherService.createTeacher(any(TeacherRequestDTO.class)))
                .thenReturn(response);
        String jsonWithoutPhone = """
                {
                    "name": "Test Teacher",
                    "email": "teacher@example.com",
                    "subject": "Mathematics",
                    "qualification": "M.Sc Mathematics",
                    "joiningDate": "2024-01-10",
                    "department": "Science"
                }
                """;
        mockMvc.perform(post("/api/admin/teachers")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonWithoutPhone))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.phone").doesNotExist());
        verify(teacherService).createTeacher(
                any(TeacherRequestDTO.class)
        );
    }
    @Test
    void adminShouldRetrieveAllTeachers() throws Exception {
        Page<TeacherResponseDTO> teacherPage = new PageImpl<>(
                List.of(sampleTeacher())
        );
        when(teacherService.getAllTeachers(0, 5, "id", "asc"))
                .thenReturn(teacherPage);
        mockMvc.perform(get("/api/admin/teachers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].name")
                        .value("Test Teacher"))
                .andExpect(jsonPath("$.totalElements").value(1));
        verify(teacherService).getAllTeachers(0, 5, "id", "asc");
    }
    @Test
    void adminShouldRetrieveTeacherById() throws Exception {
        when(teacherService.getTeacherById(1L))
                .thenReturn(sampleTeacher());
        mockMvc.perform(get("/api/admin/teachers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Test Teacher"))
                .andExpect(jsonPath("$.department").value("Science"));
        verify(teacherService).getTeacherById(1L);
    }
    @Test
    void adminShouldUpdateTeacherSuccessfully() throws Exception {
        TeacherResponseDTO response = sampleTeacher();
        when(teacherService.updateTeacher(
                org.mockito.ArgumentMatchers.eq(1L),
                any(TeacherRequestDTO.class)
        )).thenReturn(response);
        mockMvc.perform(put("/api/admin/teachers/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validTeacherJson()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Test Teacher"));
        verify(teacherService).updateTeacher(
                org.mockito.ArgumentMatchers.eq(1L),
                any(TeacherRequestDTO.class)
        );
    }
    @Test
    void adminShouldDeactivateTeacher() throws Exception {
        TeacherResponseDTO response = new TeacherResponseDTO(
                1L,
                "Test Teacher",
                "teacher@example.com",
                "9123456789",
                "Mathematics",
                "M.Sc Mathematics",
                LocalDate.of(2024, 1, 10),
                "Science",
                false
        );
        when(teacherService.updateTeacherStatus(1L, false))
                .thenReturn(response);
        mockMvc.perform(patch("/api/admin/teachers/1/status")
                        .with(csrf())
                        .param("active", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
        verify(teacherService).updateTeacherStatus(1L, false);
    }
    @Test
    void adminShouldReactivateTeacher() throws Exception {
        when(teacherService.updateTeacherStatus(1L, true))
                .thenReturn(sampleTeacher());
        mockMvc.perform(patch("/api/admin/teachers/1/status")
                        .with(csrf())
                        .param("active", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));
        verify(teacherService).updateTeacherStatus(1L, true);
    }
    @Test
    void invalidTeacherDataShouldReturnBadRequest() throws Exception {
        String invalidJson = """
                {
                    "name": "",
                    "email": "invalid-email",
                    "phone": "123",
                    "subject": "",
                    "qualification": "M.Sc",
                    "joiningDate": "2099-01-01",
                    "department": ""
                }
                """;
        mockMvc.perform(post("/api/admin/teachers")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Validation failed"));
    }
    @Test
    @WithMockUser(username = "teacher01", roles = "TEACHER")
    void teacherShouldNotAccessAdminTeacherEndpoints() throws Exception {
        mockMvc.perform(get("/api/admin/teachers"))
                .andExpect(status().isForbidden());
    }
    @Test
    @WithMockUser(username = "student01", roles = "STUDENT")
    void studentShouldNotAccessAdminTeacherEndpoints() throws Exception {
        mockMvc.perform(get("/api/admin/teachers"))
                .andExpect(status().isForbidden());
    }
}