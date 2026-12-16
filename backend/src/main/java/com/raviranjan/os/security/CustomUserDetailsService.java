package com.raviranjan.os.security;

import com.raviranjan.os.domain.entity.AdminUser;
import com.raviranjan.os.repository.AdminUserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final AdminUserRepository adminUserRepository;

    public CustomUserDetailsService(AdminUserRepository adminUserRepository) {
        this.adminUserRepository = adminUserRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String usernameOrEmail) throws UsernameNotFoundException {
        AdminUser user = adminUserRepository.findByUsernameAndDeletedAtIsNull(usernameOrEmail)
                .or(() -> adminUserRepository.findByEmailAndDeletedAtIsNull(usernameOrEmail))
                .orElseGet(() -> adminUserRepository.findAll().stream()
                        .filter(u -> u.getDeletedAt() == null &&
                                (usernameOrEmail.equalsIgnoreCase(u.getUsername()) ||
                                 usernameOrEmail.equalsIgnoreCase(u.getEmail()) ||
                                 usernameOrEmail.equalsIgnoreCase(u.getRecoveryEmail())))
                        .findFirst()
                        .orElseThrow(() -> new UsernameNotFoundException("User not found: " + usernameOrEmail)));

        return UserPrincipal.create(user);
    }

    /**
     * Administrator lookup by exact id. There is deliberately no "first administrator" fallback:
     * resolving an unknown id to somebody else is how a privilege-escalation bug is written.
     * Token-to-identity resolution lives in {@link PlatformUserDetailsService}.
     */
    public UserDetails loadUserById(UUID id) {
        AdminUser user = adminUserRepository.findById(id)
                .filter(u -> u.getDeletedAt() == null)
                .orElseThrow(() -> new UsernameNotFoundException("No administrator with id: " + id));
        return UserPrincipal.create(user);
    }
}
