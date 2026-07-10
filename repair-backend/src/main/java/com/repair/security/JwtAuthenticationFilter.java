package com.repair.security;

import com.repair.common.RoleEnum;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;
    private final RedisTokenService redisTokenService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String token = resolveToken(request);
        if (StringUtils.hasText(token) && jwtTokenProvider.validateToken(token)) {
            // 检查 token 是否被吊销
            if (redisTokenService.isTokenRevoked(token)) {
                filterChain.doFilter(request, response);
                return;
            }

            Long userId = jwtTokenProvider.getUserId(token);

            // 检查用户是否被禁用
            if (redisTokenService.isUserRevoked(userId)) {
                filterChain.doFilter(request, response);
                return;
            }

            // 检查用户活跃会话是否过期（滑动窗口）
            if (!redisTokenService.isUserActive(userId)) {
                filterChain.doFilter(request, response);
                return;
            }

            var claims = jwtTokenProvider.parseToken(token);
            String username = claims.get("username", String.class);
            int role = claims.get("role", Integer.class);

            String roleName = RoleEnum.getName(role);
            UserPrincipal principal = new UserPrincipal(
                    userId, username, role,
                    List.of(new SimpleGrantedAuthority("ROLE_" + roleName)),
                    true
            );

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
            SecurityContextHolder.getContext().setAuthentication(authentication);

            // 刷新用户活跃标记（滑动过期）
            redisTokenService.refreshUserActivity(userId);
        }
        filterChain.doFilter(request, response);
    }

    private String resolveToken(HttpServletRequest request) {
        String bearer = request.getHeader("Authorization");
        if (StringUtils.hasText(bearer) && bearer.startsWith("Bearer ")) {
            return bearer.substring(7);
        }
        return null;
    }
}
