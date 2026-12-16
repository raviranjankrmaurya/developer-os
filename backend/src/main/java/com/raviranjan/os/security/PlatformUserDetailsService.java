package com.raviranjan.os.security;

import com.raviranjan.os.domain.entity.AdminUser;
import com.raviranjan.os.domain.entity.User;
import com.raviranjan.os.repository.AdminUserRepository;
import com.raviranjan.os.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Resolves a JWT subject to exactly one identity, in exactly one table.
 *
 * <p>This class deliberately has no fallbacks. The previous implementation resolved an unknown
 * subject id to "the first administrator", which would have promoted every portfolio owner to
 * platform operator the moment a second identity type existed.</p>
 */
@Service
public class PlatformUserDetailsService {

    public static final String TYPE_ADMIN = "admin";
    public static final String TYPE_USER = "user";

    private final UserRepository userRepository;
    private final AdminUserRepository adminUserRepository;

    public PlatformUserDetailsService(UserRepository userRepository, AdminUserRepository adminUserRepository) {
        this.userRepository = userRepository;
        this.adminUserRepository = adminUserRepository;
    }

    public UserDetails loadById(UUID id, String tokenType) {
        if (TYPE_USER.equals(tokenType)) {
            User user = userRepository.findByIdAndDeletedAtIsNull(id)
                    .orElseThrow(() -> new UsernameNotFoundException("No user with id " + id));
            return AppUserPrincipal.create(user);
        }
        // "admin" and legacy tokens without a type claim: administrators only.
        AdminUser admin = adminUserRepository.findById(id)
                .filter(a -> a.getDeletedAt() == null)
                .orElseThrow(() -> new UsernameNotFoundException("No administrator with id " + id));
        return UserPrincipal.create(admin);
    }
}
