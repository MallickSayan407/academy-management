package com.subrata.studentmanagement;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.Teacher;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.repository.TeacherRepository;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PasswordWorkflowIntegrationTest {
    private static final String ADMIN_LOGIN = "admin01-test";
    private static final String TEACHER_LOGIN = "t9001";
    private static final String ADMIN_PASSWORD =
            "AdminTestPassword123!";
    private static final String OLD_TEACHER_PASSWORD =
            "TeacherOldPassword123!";
    private static final String NEW_TEACHER_PASSWORD =
            "TeacherNewPassword456!";
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserAccountRepository userAccountRepository;
    @Autowired
    private TeacherRepository teacherRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @BeforeEach
    void createIsolatedTestAccounts() {
        userAccountRepository.deleteAll();
        Teacher teacherProfile = teacherRepository
                .findByEmail("password-workflow-teacher@example.com")
                .orElseGet(Teacher::new);
        teacherProfile.setName("Password Workflow Test Teacher");
        teacherProfile.setEmail("password-workflow-teacher@example.com");
        teacherProfile.setSubject("Computer Science");
        teacherProfile.setDepartment("CSE");
        teacherProfile.setActive(true);
        teacherProfile = teacherRepository.save(teacherProfile);
        UserAccount admin = new UserAccount(
                ADMIN_LOGIN,
                passwordEncoder.encode(ADMIN_PASSWORD),
                Role.ADMIN
        );
        UserAccount teacher = new UserAccount(
                TEACHER_LOGIN,
                passwordEncoder.encode(OLD_TEACHER_PASSWORD),
                Role.TEACHER
        );
        teacher.setTeacher(teacherProfile);
        userAccountRepository.save(admin);
        userAccountRepository.save(teacher);
    }
    @Test
    void completeAdminResetAndTeacherPasswordChangeWorkflow()
            throws Exception {
        // 1. Admin login
        MvcResult adminLoginResult = mockMvc.perform(
                        post("/api/auth/login")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "loginId": "admin01-test",
                                          "password": "AdminTestPassword123!"
                                        }
                                        """))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession adminSession =
                (MockHttpSession) adminLoginResult
                        .getRequest()
                        .getSession(false);
        assertNotNull(adminSession, "Admin session should exist");
        // 2. Admin resets Teacher password
        MvcResult resetResult = mockMvc.perform(
                        post("/api/admin/user-accounts/t9001/reset-password")
                                .session(adminSession)
                                .with(csrf()))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(
                "no-store",
                resetResult.getResponse().getHeader("Cache-Control")
                        .split(",")[0].trim()
        );
        JsonNode resetJson = objectMapper.readTree(
                resetResult.getResponse().getContentAsString()
        );
        assertEquals(TEACHER_LOGIN, resetJson.get("loginId").asText());
        assertTrue(resetJson.get("passwordChangeRequired").asBoolean());
        String temporaryPassword =
                resetJson.get("temporaryPassword").asText();
        assertNotNull(temporaryPassword);
        assertFalse(temporaryPassword.isBlank());
        // 3. Verify that the reset flag was saved
        UserAccount resetTeacher = userAccountRepository
                .findByLoginId(TEACHER_LOGIN)
                .orElseThrow();
        assertTrue(resetTeacher.isPasswordChangeRequired());
        assertTrue(passwordEncoder.matches(
                temporaryPassword,
                resetTeacher.getPasswordHash()
        ));
        // 4. Teacher logs in using the temporary password
        MvcResult teacherLoginResult = mockMvc.perform(
                        post("/api/auth/login")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(
                                        new LoginRequestPayload(
                                                TEACHER_LOGIN,
                                                temporaryPassword
                                        )
                                )))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession teacherSession =
                (MockHttpSession) teacherLoginResult
                        .getRequest()
                        .getSession(false);
        assertNotNull(teacherSession, "Teacher session should exist");
        // 5. Teacher cannot access protected APIs yet
        mockMvc.perform(
                        get("/api/students")
                                .session(teacherSession))
                .andExpect(status().isForbidden());
        // 6. Teacher changes the password
        mockMvc.perform(
                        post("/api/auth/change-password")
                                .session(teacherSession)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "currentPassword": "%s",
                                          "newPassword": "%s",
                                          "confirmPassword": "%s"
                                        }
                                        """.formatted(
                                                temporaryPassword,
                                                NEW_TEACHER_PASSWORD,
                                                NEW_TEACHER_PASSWORD
                                        )))
                .andExpect(status().isOk());
        // 7. The previous session must be invalidated
        assertTrue(
                teacherSession.isInvalid(),
                "Previous teacher session should be invalidated"
        );
        // 8. Password change flag must be cleared
        UserAccount changedTeacher = userAccountRepository
                .findByLoginId(TEACHER_LOGIN)
                .orElseThrow();
        assertFalse(changedTeacher.isPasswordChangeRequired());
        assertTrue(passwordEncoder.matches(
                NEW_TEACHER_PASSWORD,
                changedTeacher.getPasswordHash()
        ));
        // 9. Teacher logs in with the new password
        MvcResult newLoginResult = mockMvc.perform(
                        post("/api/auth/login")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "loginId": "t9001",
                                          "password": "%s"
                                        }
                                        """.formatted(NEW_TEACHER_PASSWORD)))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession newTeacherSession =
                (MockHttpSession) newLoginResult
                        .getRequest()
                        .getSession(false);
        assertNotNull(newTeacherSession);
        // 10. Teacher can access their own profile after changing the password.
        mockMvc.perform(
                        get("/api/teacher/me")
                                .session(newTeacherSession))
                .andExpect(status().isOk());
        // Student management remains restricted to administrators.
        mockMvc.perform(
                        get("/api/students")
                                .session(newTeacherSession))
                .andExpect(status().isForbidden());
    }
    @Test
    void existingTeacherSessionMustBeBlockedAfterAdminPasswordReset()
            throws Exception {
        // 1. Teacher logs in normally before the password reset.
        MvcResult teacherLoginResult = mockMvc.perform(
                        post("/api/auth/login")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "loginId": "t9001",
                                          "password": "TeacherOldPassword123!"
                                        }
                                        """))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession teacherSession =
                (MockHttpSession) teacherLoginResult
                        .getRequest()
                        .getSession(false);
        assertNotNull(teacherSession);
        // 2. Confirm that the teacher can access their own profile.
        mockMvc.perform(
                        get("/api/teacher/me")
                                .session(teacherSession))
                .andExpect(status().isOk());
        // 3. Admin logs in using a separate session.
        MvcResult adminLoginResult = mockMvc.perform(
                        post("/api/auth/login")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "loginId": "admin01-test",
                                          "password": "AdminTestPassword123!"
                                        }
                                        """))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession adminSession =
                (MockHttpSession) adminLoginResult
                        .getRequest()
                        .getSession(false);
        assertNotNull(adminSession);
        // 4. Admin resets the teacher's password.
        mockMvc.perform(
                        post("/api/admin/user-accounts/t9001/reset-password")
                                .session(adminSession)
                                .with(csrf()))
                .andExpect(status().isOk());
        // 5. The old teacher session must now be blocked by the password-reset requirement.
        mockMvc.perform(
                        get("/api/teacher/me")
                                .session(teacherSession))
                .andExpect(status().isForbidden());
    }
    @Test
    void adminMustNotResetOwnPassword() throws Exception {
        MvcResult loginResult = mockMvc.perform(
                        post("/api/auth/login")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "loginId": "admin01-test",
                                          "password": "AdminTestPassword123!"
                                        }
                                        """))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession adminSession =
                (MockHttpSession) loginResult
                        .getRequest()
                        .getSession(false);
        assertNotNull(adminSession);
        mockMvc.perform(
                        post("/api/admin/user-accounts/admin01-test/reset-password")
                                .session(adminSession)
                                .with(csrf()))
                .andExpect(status().isForbidden());
        UserAccount admin = userAccountRepository
                .findByLoginId(ADMIN_LOGIN)
                .orElseThrow();
        assertFalse(admin.isPasswordChangeRequired());
        assertTrue(passwordEncoder.matches(
                ADMIN_PASSWORD,
                admin.getPasswordHash()
        ));
    }
    private record LoginRequestPayload(
            String loginId,
            String password
    ) {
    }
}