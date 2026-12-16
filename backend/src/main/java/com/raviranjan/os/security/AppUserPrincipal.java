package com.raviranjan.os.security;

import com.raviranjan.os.domain.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Authenticated platform user (portfolio owner). Kept separate from {@link UserPrincipal},
 * which represents the platform operator, so a user id can never resolve to an administrator.
 */
public class AppUserPrincipal implements UserDetails {

    private final UUID id;
    private final String username;
    private final String email;
    private final String password;
    private final boolean enabled;
    private final Collection<? extends GrantedAuthority> authorities;

    public AppUserPrincipal(UUID id, String username, String email, String password,
                            boolean enabled, Collection<? extends GrantedAuthority> authorities) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.password = password;
        this.enabled = enabled;
        this.authorities = authorities;
    }

    public static AppUserPrincipal create(User user) {
        Set<GrantedAuthority> authorities = new HashSet<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
        if (user.getRoles() != null) {
            user.getRoles().forEach(role -> {
                if (role != null && role.getName() != null && !role.getName().isBlank()) {
                    String name = role.getName().trim();
                    authorities.add(new SimpleGrantedAuthority(name));
                    if (!name.startsWith("ROLE_")) {
                        authorities.add(new SimpleGrantedAuthority("ROLE_" + name));
                    }
                }
            });
        }
        return new AppUserPrincipal(user.getId(), user.getUsername(), user.getEmail(),
                user.getPasswordHash(), user.isActive(), authorities);
    }

    public UUID getId() { return id; }
    public String getEmail() { return email; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() { return authorities; }
    @Override
    public String getPassword() { return password; }
    @Override
    public String getUsername() { return username; }
    @Override
    public boolean isAccountNonExpired() { return true; }
    @Override
    public boolean isAccountNonLocked() { return true; }
    @Override
    public boolean isCredentialsNonExpired() { return true; }
    @Override
    public boolean isEnabled() { return enabled; }
}
