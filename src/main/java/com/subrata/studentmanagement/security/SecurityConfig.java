
package com.subrata.studentmanagement.security;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

import static org.springframework.security.config.Customizer.withDefaults;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public PasswordChangeRequiredFilter passwordChangeRequiredFilter(
            com.subrata.studentmanagement.repository.UserAccountRepository
                    userAccountRepository) {
        return new PasswordChangeRequiredFilter(userAccountRepository);
    }

    // Prevent Spring Boot from registering this filter outside
    // the Spring Security filter chain.
    @Bean
    public FilterRegistrationBean<PasswordChangeRequiredFilter>
            passwordChangeRequiredFilterRegistration(
                    PasswordChangeRequiredFilter filter) {

        FilterRegistrationBean<PasswordChangeRequiredFilter> registration =
                new FilterRegistrationBean<>();

        registration.setFilter(filter);
        registration.setEnabled(false);

        return registration;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            org.springframework.security.config.annotation.web.builders.HttpSecurity http,
            SecurityContextRepository securityContextRepository,
            PasswordChangeRequiredFilter passwordChangeRequiredFilter)
            throws Exception {

        http
            .securityContext(context -> context
                    .securityContextRepository(securityContextRepository))

            .sessionManagement(session -> session
                    .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))

            .csrf(withDefaults())

            .formLogin(form -> form.disable())

            .httpBasic(basic -> basic.disable())

            .exceptionHandling(exceptions -> exceptions
                    .authenticationEntryPoint((request, response, exception) ->
                            response.sendError(
                                    HttpServletResponse.SC_UNAUTHORIZED,
                                    "Authentication required"))
                    .accessDeniedHandler((request, response, exception) ->
                            response.sendError(
                                    HttpServletResponse.SC_FORBIDDEN,
                                    "Access denied")))

            .addFilterBefore(
                    passwordChangeRequiredFilter,
                    AuthorizationFilter.class)

            .authorizeHttpRequests(auth -> auth

                    // Public authentication endpoints
                    .requestMatchers(
                            HttpMethod.GET,
                            "/api/auth/csrf"
                    ).permitAll()

                    .requestMatchers(
                            HttpMethod.POST,
                            "/api/auth/login"
                    ).permitAll()

                    // Authentication information
                    .requestMatchers(
                            HttpMethod.GET,
                            "/api/auth/me"
                    ).permitAll()

                    // Password change and logout
                    .requestMatchers(
                            HttpMethod.POST,
                            "/api/auth/change-password",
                            "/api/auth/logout"
                    ).authenticated()

                    // Swagger
                    .requestMatchers(
                            "/v3/api-docs/**",
                            "/swagger-ui/**",
                            "/swagger-ui.html"
                    ).permitAll()

                    // ADMIN access
                    .requestMatchers("/api/admin/**")
                    .hasRole("ADMIN")

                    // TEACHER access
                    .requestMatchers("/api/teacher/**")
                    .hasRole("TEACHER")

                    // STUDENT access
                    .requestMatchers("/api/student/**")
                    .hasRole("STUDENT")

                    // Global student management is ADMIN-only.
                    // Teachers use their separately scoped group APIs.
                    .requestMatchers("/api/students/**")
                    .hasRole("ADMIN")

                    // Everything else requires authentication
                    .anyRequest().authenticated()
            );

        return http.build();
    }
}
