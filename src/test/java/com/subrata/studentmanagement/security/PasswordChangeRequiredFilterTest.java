package com.subrata.studentmanagement.security;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;
class PasswordChangeRequiredFilterTest {
    private PasswordChangeRequiredFilter filter;
    private UserAccountRepository userAccountRepository;
    @BeforeEach
    void setUp() {
        userAccountRepository = mock(UserAccountRepository.class);
        filter = new PasswordChangeRequiredFilter(userAccountRepository);
        SecurityContextHolder.clearContext();
    }
    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }
    @Test
    void databasePasswordChangeRequiredBlocksNormalExistingSession()
            throws Exception {
        authenticateNormally();
        configureAccount(true, true);
        assertBlocked("GET", "/api/students", 403);
    }
    @Test
    void databasePasswordChangeRequiredBlocksEvenWhenSessionAuthorityIsStale()
            throws Exception {
        authenticateWithPasswordChangeRequired();
        configureAccount(false, true);
        assertAllowed("GET", "/api/students");
    }
    @Test
    void passwordChangeRequiredUserCanAccessCsrfEndpoint()
            throws Exception {
        authenticateNormally();
        configureAccount(true, true);
        assertAllowed("GET", "/api/auth/csrf");
    }
    @Test
    void passwordChangeRequiredUserCanAccessCurrentUserEndpoint()
            throws Exception {
        authenticateNormally();
        configureAccount(true, true);
        assertAllowed("GET", "/api/auth/me");
    }
    @Test
    void passwordChangeRequiredUserCanAccessChangePasswordEndpoint()
            throws Exception {
        authenticateNormally();
        configureAccount(true, true);
        assertAllowed("POST", "/api/auth/change-password");
    }
    @Test
    void passwordChangeRequiredUserCanAccessLogoutEndpoint()
            throws Exception {
        authenticateNormally();
        configureAccount(true, true);
        assertAllowed("POST", "/api/auth/logout");
    }
    @Test
    void passwordChangeRequiredUserCanAccessLoginEndpoint()
            throws Exception {
        authenticateNormally();
        configureAccount(true, true);
        assertAllowed("POST", "/api/auth/login");
    }
    @Test
    void normalAuthenticatedUserCanAccessProtectedApi()
            throws Exception {
        authenticateNormally();
        configureAccount(false, true);
        assertAllowed("GET", "/api/students");
    }
    @Test
    void disabledAccountCannotAccessProtectedApi()
            throws Exception {
        authenticateNormally();
        configureAccount(false, false);
        assertBlocked("GET", "/api/students", 401);
    }
    @Test
    void missingAccountCannotAccessProtectedApi()
            throws Exception {
        authenticateNormally();
        when(userAccountRepository.findByLoginId("s1001"))
                .thenReturn(Optional.empty());
        assertBlocked("GET", "/api/students", 401);
    }
    @Test
    void unauthenticatedUserPassesThroughFilter()
            throws Exception {
        SecurityContextHolder.clearContext();
        assertAllowedWithoutAccountLookup("GET", "/api/students");
    }
    @Test
    void nonApiRequestPassesThroughWithoutAccountLookup()
            throws Exception {
        authenticateNormally();
        assertAllowedWithoutAccountLookup("GET", "/swagger-ui/index.html");
    }
    private void configureAccount(
            boolean passwordChangeRequired,
            boolean enabled) {
        UserAccount account = new UserAccount(
                "s1001",
                "encoded-password",
                Role.STUDENT
        );
        account.setPasswordChangeRequired(passwordChangeRequired);
        account.setEnabled(enabled);
        when(userAccountRepository.findByLoginId("s1001"))
                .thenReturn(Optional.of(account));
    }
    private void authenticateNormally() {
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        "s1001",
                        "N/A",
                        List.of(
                                new SimpleGrantedAuthority("ROLE_STUDENT")
                        )
                );
        SecurityContextHolder.getContext()
                .setAuthentication(authentication);
    }
    private void authenticateWithPasswordChangeRequired() {
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        "s1001",
                        "N/A",
                        List.of(
                                new SimpleGrantedAuthority("ROLE_STUDENT"),
                                new SimpleGrantedAuthority(
                                        "PASSWORD_CHANGE_REQUIRED"
                                )
                        )
                );
        SecurityContextHolder.getContext()
                .setAuthentication(authentication);
    }
    private void assertAllowed(String method, String path)
            throws Exception {
        MockHttpServletRequest request =
                new MockHttpServletRequest(method, path);
        request.setServletPath(path);
        MockHttpServletResponse response =
                new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        filter.doFilter(request, response, chain);
        verify(chain).doFilter(request, response);
        assertEquals(200, response.getStatus());
    }
    private void assertAllowedWithoutAccountLookup(
            String method,
            String path) throws Exception {
        MockHttpServletRequest request =
                new MockHttpServletRequest(method, path);
        request.setServletPath(path);
        MockHttpServletResponse response =
                new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        filter.doFilter(request, response, chain);
        verify(chain).doFilter(request, response);
        verifyNoInteractions(userAccountRepository);
    }
    private void assertBlocked(
            String method,
            String path,
            int expectedStatus) throws Exception {
        MockHttpServletRequest request =
                new MockHttpServletRequest(method, path);
        request.setServletPath(path);
        MockHttpServletResponse response =
                new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        filter.doFilter(request, response, chain);
        assertEquals(expectedStatus, response.getStatus());
        verifyNoInteractions(chain);
    }
}