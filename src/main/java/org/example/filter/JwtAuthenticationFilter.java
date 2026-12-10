package org.example.filter;

import com.alibaba.fastjson2.JSON;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.config.SecurityProperties;
import org.example.response.Result;
import org.example.utils.JwtUtils;
import org.example.utils.RedisUtils;
import org.jspecify.annotations.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;


import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Slf4j
@RequiredArgsConstructor
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtils jwtUtils;
    private final RedisUtils redisUtils;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();
    private final SecurityProperties securityProperties;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain)
            throws ServletException, IOException {

        String requestPath = request.getServletPath();
        log.info("Processing request: {}", requestPath);

        // 1. 公开路径直接放行
        if (isPublicPath(requestPath)) {
            filterChain.doFilter(request, response);
            return;
        }

        // 2. 从 Header 获取 token
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            sendUnauthorizedResponse(response, "缺少认证令牌");
            return;
        }

        String token = authHeader.substring(7);
        String username;
        try {
            username = jwtUtils.getUsernameFromToken(token);
            log.debug("解析到的令牌信息: {}", username);
        } catch (Exception e) {
            log.warn("令牌解析失败: {}", e.getMessage());
            sendUnauthorizedResponse(response, "令牌无效");
            return;
        }

        // 3. 如果 SecurityContext 中已有认证信息，跳过重复校验
        if (SecurityContextHolder.getContext().getAuthentication() == null) {

            // 4. 校验 Redis 中是否存在该用户的 token（判断是否过期/被踢出）
            String tokenKey = "auth:token:" + username;
            Object redisTokenObj = redisUtils.get(tokenKey);
            if (redisTokenObj == null) {
                sendUnauthorizedResponse(response, "令牌已过期");
                return;
            }

            // 5. 校验 Redis 中的 token 与请求中的 token 是否一致
            if (!token.equals(redisTokenObj.toString())) {
                sendUnauthorizedResponse(response, "令牌无效");
                return;
            }

            // 6. 校验 JWT 签名和有效期
            if (!jwtUtils.validateToken(token)) {
                sendUnauthorizedResponse(response, "令牌无效");
                return;
            }

            // 7. 将认证信息存入 SecurityContext
            // TODO: 后续可从数据库/Redis加载用户权限列表，替换 emptyList
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(username, null, Collections.emptyList());
            SecurityContextHolder.getContext().setAuthentication(authentication);
        }

        // 8. 继续过滤链
        filterChain.doFilter(request, response);
    }


    /**
     * 发送未授权响应
     */
    private void sendUnauthorizedResponse(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");

        // 使用统一的Result类生成响应
        Result<Void> result = Result.error(HttpServletResponse.SC_UNAUTHORIZED, message);
        response.getWriter().write(JSON.toJSONString(result));
    }

    /**
     * 判断是否为公开路径
     */
    private boolean isPublicPath(String requestPath) {
        List<String> paths = securityProperties.getPermitAll();
        if (paths == null) {
            return false;
        }

        for (String publicPath : paths) {
            if (pathMatcher.match(publicPath, requestPath)) {
                return true;
            }
        }
        return false;
    }
}
