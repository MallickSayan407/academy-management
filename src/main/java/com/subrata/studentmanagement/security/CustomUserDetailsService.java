package com.subrata.studentmanagement.security;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;
@Service
public class CustomUserDetailsService implements UserDetailsService {
    private final UserAccountRepository userAccountRepository;
    public CustomUserDetailsService(
            UserAccountRepository userAccountRepository) {
        this.userAccountRepository = userAccountRepository;
    }
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String loginId)
            throws UsernameNotFoundException {
        UserAccount account = userAccountRepository
                .findByLoginId(loginId)
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "Invalid login ID or password"));
        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority(
                "ROLE_" + account.getRole().name()));
        if (account.isPasswordChangeRequired()) {
            authorities.add(new SimpleGrantedAuthority(
                    "PASSWORD_CHANGE_REQUIRED"));
        }
        return User.withUsername(account.getLoginId())
                .password(account.getPasswordHash())
                .authorities(authorities)
                .disabled(!account.isEnabled())
                .build();
    }
}
