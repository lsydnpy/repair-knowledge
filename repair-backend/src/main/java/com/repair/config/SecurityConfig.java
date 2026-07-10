package com.repair.config;

import com.repair.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Spring Security 配置
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    /**
     * 安全过滤链
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .cors(cors -> {})
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // 允许 ASYNC 和 ERROR 请求（针对 SseEmitter 和全局异常处理）
                .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ASYNC, jakarta.servlet.DispatcherType.ERROR, jakarta.servlet.DispatcherType.FORWARD).permitAll()
                // 公开端点
                .requestMatchers("/api/auth/login").permitAll()
                .requestMatchers("/api/auth/logout").permitAll()
                .requestMatchers("/api/auth/register").permitAll()
                .requestMatchers("/api/auth/phone-login").permitAll()
                .requestMatchers("/api/user/sms/code").permitAll()
                .requestMatchers("/api/user/password/reset").permitAll()
                .requestMatchers("/error").permitAll()
                // 文件访问
                .requestMatchers("/files/**").permitAll()
                .requestMatchers("/api/file/download/**").permitAll()
                // 静态资源（摩托车维修图片等）
                .requestMatchers("/motorcycle_images/**").permitAll()
                .requestMatchers("/uploads/**").permitAll()
                // H5 移动页面
                .requestMatchers("/h5/**").permitAll()
                // 诊断
                .requestMatchers("/api/diagnosis/**").permitAll()
                // 设备管理 + 仪表盘
                .requestMatchers("/api/device/**").permitAll()
                .requestMatchers("/api/dashboard/**").permitAll()
                // 方案导出
                .requestMatchers("/api/plan/**").permitAll()
                // 智能推荐
                .requestMatchers("/api/recommend/**").permitAll()
                // 🔧 开发临时
                .requestMatchers("/api/dev/**").permitAll()
                // 其余接口均需认证
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
