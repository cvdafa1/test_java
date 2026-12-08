package org.example.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public BCryptPasswordEncoder bCryptPasswordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        // 放行 Swagger 所有相关路径，必须放在 anyRequest() 之前
                        .requestMatchers(
                                "/swagger-ui/**",
                                "/v3/api-docs/**",
                                "/swagger-resources/**",
                                "/webjars/**",
                                "/springdoc/**", // 如果用的是 springdoc，建议加上
                                "/sys/**", // 还没有校验的暂时放行测试
                                "/upload/**"
                        ).permitAll()
                        // 其他所有请求仍需认证
                        .anyRequest().authenticated()
                )
                // 如果不需要 CSRF 保护（常见于前后端分离或纯 API 项目），可以关闭
                .csrf(csrf -> csrf.disable());

        return http.build();
    }
}
