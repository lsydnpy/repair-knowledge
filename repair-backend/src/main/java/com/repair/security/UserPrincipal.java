package com.repair.security;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;

@Getter
@AllArgsConstructor
public class UserPrincipal implements UserDetails {

    private final Long userId;
    private final String username;
    private final String password;
    private final int role;
    private final Collection<? extends GrantedAuthority> authorities;
    private final boolean enabled;

    // 保持向后兼容的构造器（JWT 模式无密码）
    public UserPrincipal(Long userId, String username, int role,
                         Collection<? extends GrantedAuthority> authorities) {
        this(userId, username, null, role, authorities, true);
    }

    public UserPrincipal(Long userId, String username, int role,
                         Collection<? extends GrantedAuthority> authorities, boolean enabled) {
        this(userId, username, null, role, authorities, enabled);
    }

    @Override
    public String getPassword() { return password; }

    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return true; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    @Override
    public boolean isEnabled() { return enabled; }
}
