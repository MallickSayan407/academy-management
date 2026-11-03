package com.subrata.studentmanagement.security;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
public class PasswordChangeRequiredFilter extends OncePerRequestFilter {
    private final UserAccountRepository userAccountRepository;
    public PasswordChangeRequiredFilter(
            UserAccountRepository userAccountRepository) {
        this.userAccountRepository = userAccountRepository;
    }
    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {
        String contextPath = request.getContextPath();
        String path = request.getRequestURI();
        if (contextPath != null
                && !contextPath.isEmpty()
                && path.startsWith(contextPath)) {
            path = path.substring(contextPath.length());
        }
        if (!path.startsWith("/api/")) {
            filterChain.doFilter(request, response);
            return;
        }
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();
        boolean authenticated =
                authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
        if (!authenticated) {
            filterChain.doFilter(request, response);
            return;
        }
        UserAccount account = userAccountRepository
                .findByLoginId(authentication.getName())
                .orElse(null);
        // An authenticated session must belong to an existing,
        // enabled account.
        if (account == null || !account.isEnabled()) {
            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Account is unavailable"
            );
            return;
        }
        boolean allowedDuringPasswordChange =
                ("GET".equals(request.getMethod())
                        && ("/api/auth/csrf".equals(path)
                        || "/api/auth/me".equals(path)))
                || ("POST".equals(request.getMethod())
                        && ("/api/auth/login".equals(path)
                        || "/api/auth/change-password".equals(path)
                        || "/api/auth/logout".equals(path)));
        // Always use the current database value, not the
        // potentially outdated session authority.
        if (account.isPasswordChangeRequired()
                && !allowedDuringPasswordChange) {
            response.sendError(
                    HttpServletResponse.SC_FORBIDDEN,
                    "Password change required before accessing this resource"
            );
            return;
        }
        filterChain.doFilter(request, response);
    }
}