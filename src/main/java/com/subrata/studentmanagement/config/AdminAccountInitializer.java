
package com.subrata.studentmanagement.config;

import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.repository.UserAccountRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.StringUtils;

@Configuration
public class AdminAccountInitializer {

    private static final Logger log =
            LoggerFactory.getLogger(AdminAccountInitializer.class);

    @Bean
    CommandLineRunner initializeAdminAccount(
            UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.bootstrap-admin.login-id:}") String loginId,
            @Value("${app.bootstrap-admin.password:}") String password) {

        return args -> {
            if (!StringUtils.hasText(loginId)
                    && !StringUtils.hasText(password)) {
                log.info(
                    "Admin bootstrap skipped: no bootstrap credentials configured."
                );
                return;
            }

            if (!StringUtils.hasText(loginId)
                    || !StringUtils.hasText(password)) {
                throw new IllegalStateException(
                    "Both app.bootstrap-admin.login-id and "
                    + "app.bootstrap-admin.password must be configured."
                );
            }

            if (password.length() < 12) {
                throw new IllegalStateException(
                    "Bootstrap admin password must contain at least 12 characters."
                );
            }

            if (userAccountRepository.existsByLoginId(loginId)) {
                log.info(
                    "Admin bootstrap skipped: account '{}' already exists.",
                    loginId
                );
                return;
            }

            UserAccount admin = new UserAccount(
                    loginId,
                    passwordEncoder.encode(password),
                    Role.ADMIN
            );

            userAccountRepository.save(admin);

            log.info(
                "Initial ADMIN account '{}' created successfully.",
                loginId
            );
        };
    }
}
