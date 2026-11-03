package com.subrata.studentmanagement.controller;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import com.subrata.studentmanagement.security.SecurityConfig;
import com.subrata.studentmanagement.service.PasswordManagementService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import java.util.Optional;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @MockitoBean
    private AuthenticationManager authenticationManager;
    @MockitoBean
    private UserAccountRepository userAccountRepository;
    @MockitoBean
    private PasswordManagementService passwordManagementService;
    @BeforeEach
    void configureAuthenticatedTestAccount() {
        org.mockito.Mockito.lenient()
                .when(userAccountRepository.findByLoginId(
                        org.mockito.ArgumentMatchers.anyString()
                ))
                .thenAnswer(invocation -> {
                    String loginId = invocation.getArgument(0);
                    UserAccount account = new UserAccount(
                            loginId,
                            "encoded-test-password",
                            Role.STUDENT
                    );
                    account.setEnabled(true);
                    account.setPasswordChangeRequired(false);
                    return Optional.of(account);
                });
    }
    @Test
    void loginShouldReturnUserDetailsWhenCredentialsAreValid()
            throws Exception {
        UserAccount account =
                new UserAccount(
                        "admin01",
                        "encoded-password",
                        Role.ADMIN
                );
        Authentication authentication =
                new UsernamePasswordAuthenticationToken(
                        "admin01",
                        null,
                        List.of(
                                new SimpleGrantedAuthority("ROLE_ADMIN")
                        )
                );
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenReturn(authentication);
        when(userAccountRepository.findByLoginId("admin01"))
                .thenReturn(Optional.of(account));
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "loginId": "admin01",
                                  "password": "CorrectPassword123!"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loginId").value("admin01"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }
    @Test
    void loginShouldReturnUnauthorizedWhenCredentialsAreInvalid()
            throws Exception {
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(
                        new BadCredentialsException("Invalid credentials")
                );
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "loginId": "admin01",
                                  "password": "WrongPassword"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message")
                        .value("Invalid login ID or password"));
    }
    @Test
    void loginShouldNotSaveSecurityContextWhenAccountCannotBeLoaded()
            throws Exception {
        Authentication authentication =
                new UsernamePasswordAuthenticationToken(
                        "admin01",
                        null,
                        List.of(
                                new SimpleGrantedAuthority("ROLE_ADMIN")
                        )
                );
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenReturn(authentication);
        when(userAccountRepository.findByLoginId("admin01"))
                .thenReturn(Optional.empty());
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "loginId": "admin01",
                                  "password": "CorrectPassword123!"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message")
                        .value("Invalid login ID or password"));
    }
    @Test
    @WithMockUser(username = "admin01", roles = "ADMIN")
    void currentUserShouldReturnAuthenticatedUser()
            throws Exception {
        UserAccount account =
                new UserAccount(
                        "admin01",
                        "encoded-password",
                        Role.ADMIN
                );
        when(userAccountRepository.findByLoginId("admin01"))
                .thenReturn(Optional.of(account));
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loginId").value("admin01"))
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }
    @Test
    @WithMockUser(username = "admin01", roles = "ADMIN")
    void logoutShouldReturnNoContent() throws Exception {
        mockMvc.perform(post("/api/auth/logout")
                        .with(csrf()))
                .andExpect(status().isNoContent());
    }
    @Test
    void csrfEndpointShouldReturnToken() throws Exception {
        mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }
}