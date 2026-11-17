package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.AuthResponse;
import com.subrata.studentmanagement.dto.ChangePasswordRequest;
import com.subrata.studentmanagement.dto.LoginRequest;
import com.subrata.studentmanagement.dto.PasswordChangeResponse;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import com.subrata.studentmanagement.service.PasswordManagementService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final UserAccountRepository userAccountRepository;
    private final SecurityContextRepository securityContextRepository;
    private final PasswordManagementService passwordManagementService;
    public AuthController(
            AuthenticationManager authenticationManager,
            UserAccountRepository userAccountRepository,
            SecurityContextRepository securityContextRepository,
            PasswordManagementService passwordManagementService) {
        this.authenticationManager = authenticationManager;
        this.userAccountRepository = userAccountRepository;
        this.securityContextRepository = securityContextRepository;
        this.passwordManagementService = passwordManagementService;
    }
    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken csrfToken) {
        return Map.of("token", csrfToken.getToken());
    }
    @PostMapping("/login")
    public ResponseEntity<?> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        try {
            Authentication authentication =
                    authenticationManager.authenticate(
                            new UsernamePasswordAuthenticationToken(
                                    request.loginId(),
                                    request.password()
                            )
                    );
            // Verify that the authenticated account still exists
            // before changing or creating any authenticated session.
            UserAccount account = userAccountRepository
                    .findByLoginId(authentication.getName())
                    .orElseThrow(() -> new AuthenticationServiceException(
                            "Authenticated account could not be loaded"
                    ));
            SecurityContext context =
                    SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            // Invalidate the previous session only after account verification.
            HttpSession existingSession = httpRequest.getSession(false);
            if (existingSession != null) {
                existingSession.invalidate();
            }
            httpRequest.getSession(true);
            SecurityContextHolder.setContext(context);
            securityContextRepository.saveContext(
                    context,
                    httpRequest,
                    httpResponse
            );
            return ResponseEntity.ok(
                    new AuthResponse(
                            account.getId(),
                            account.getLoginId(),
                            account.getRole(),
                            account.isPasswordChangeRequired()
                    )
            );
        } catch (AuthenticationException exception) {
            SecurityContextHolder.clearContext();
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "message",
                            "Invalid login ID or password"
                    ));
        }
    }
    @GetMapping("/me")
    public ResponseEntity<AuthResponse> currentUser(
            Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return userAccountRepository
                .findByLoginId(authentication.getName())
                .map(account -> ResponseEntity.ok(
                        new AuthResponse(
                                account.getId(),
                                account.getLoginId(),
                                account.getRole(),
                                account.isPasswordChangeRequired()
                        )
                ))
                .orElseGet(() ->
                        ResponseEntity.status(HttpStatus.UNAUTHORIZED).build()
                );
    }
    @PostMapping("/change-password")
    public ResponseEntity<PasswordChangeResponse> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        passwordManagementService.changePassword(
                authentication.getName(),
                request
        );
        // Invalidate the current session after a successful password change.
        new SecurityContextLogoutHandler()
                .logout(httpRequest, httpResponse, authentication);
        return ResponseEntity.ok(
                new PasswordChangeResponse(
                        "Password changed successfully. Please log in again.",
                        false
                )
        );
    }
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) {
        new SecurityContextLogoutHandler()
                .logout(request, response, authentication);
        return ResponseEntity.noContent().build();
    }
}