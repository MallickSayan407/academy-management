package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.AcademicGroupSubjectResponseDTO;
import com.subrata.studentmanagement.dto.StudentResponseDTO;
import com.subrata.studentmanagement.entity.AcademicGroup;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.StudentEnrollment;
import com.subrata.studentmanagement.entity.StudentEnrollmentStatus;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.GlobalExceptionHandler;
import com.subrata.studentmanagement.exception.StudentEnrollmentNotFoundException;
import com.subrata.studentmanagement.repository.StudentEnrollmentRepository;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import com.subrata.studentmanagement.security.CustomUserDetailsService;
import com.subrata.studentmanagement.security.SecurityConfig;
import com.subrata.studentmanagement.service.StudentAccountService;
import com.subrata.studentmanagement.service.SubjectManagementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import java.util.Optional;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@WebMvcTest(StudentSubjectController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class StudentSubjectControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private StudentAccountService studentAccountService;
    @MockitoBean
    private StudentEnrollmentRepository studentEnrollmentRepository;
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
                            loginId, "encoded-test-password", Role.STUDENT);
                    account.setEnabled(true);
                    account.setPasswordChangeRequired(false);
                    return Optional.of(account);
                });
    }
    @Test
    @WithMockUser(username = "student01", roles = "STUDENT")
    void studentShouldRetrieveSubjectsForOwnActiveGroup() throws Exception {
        StudentEnrollment enrollment = mock(StudentEnrollment.class);
        AcademicGroup group = mock(AcademicGroup.class);
        when(studentAccountService.getCurrentStudentProfile("student01"))
                .thenReturn(new StudentResponseDTO(
                        7L, "Test Student", "student@example.com",
                        "CSE", 2, "9123456789"));
        when(studentEnrollmentRepository.findByStudentIdAndStatus(
                7L, StudentEnrollmentStatus.ACTIVE))
                .thenReturn(Optional.of(enrollment));
        when(enrollment.getAcademicGroup()).thenReturn(group);
        when(group.getId()).thenReturn(20L);
        when(subjectManagementService.getActiveAcademicGroupSubjects(20L))
                .thenReturn(List.of(new AcademicGroupSubjectResponseDTO(
                        10L, 20L, "CSE", 2,
                        1L, "CS101", "Programming Fundamentals",
                        4L, "Test Teacher", true, null, null)));
        mockMvc.perform(get("/api/student/subjects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].subjectCode").value("CS101"))
                .andExpect(jsonPath("$[0].academicGroupId").value(20))
                .andExpect(header().string("Cache-Control", "no-store"));
        verify(studentEnrollmentRepository).findByStudentIdAndStatus(
                7L, StudentEnrollmentStatus.ACTIVE);
        verify(subjectManagementService).getActiveAcademicGroupSubjects(20L);
    }
    @Test
    @WithMockUser(username = "student01", roles = "STUDENT")
    void studentWithoutActiveEnrollmentShouldReceiveNotFound() throws Exception {
        when(studentAccountService.getCurrentStudentProfile("student01"))
                .thenReturn(new StudentResponseDTO(
                        7L, "Test Student", "student@example.com",
                        "CSE", 2, "9123456789"));
        when(studentEnrollmentRepository.findByStudentIdAndStatus(
                7L, StudentEnrollmentStatus.ACTIVE))
                .thenReturn(Optional.empty());
        mockMvc.perform(get("/api/student/subjects"))
                .andExpect(status().isNotFound());
        verifyNoInteractions(subjectManagementService);
    }
    @Test
    @WithMockUser(username = "teacher01", roles = "TEACHER")
    void teacherShouldNotAccessStudentSubjects() throws Exception {
        mockMvc.perform(get("/api/student/subjects"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(studentAccountService, studentEnrollmentRepository,
                subjectManagementService);
    }
    @Test
    @WithMockUser(username = "admin01", roles = "ADMIN")
    void adminShouldNotAccessStudentSubjects() throws Exception {
        mockMvc.perform(get("/api/student/subjects"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(studentAccountService, studentEnrollmentRepository,
                subjectManagementService);
    }
}