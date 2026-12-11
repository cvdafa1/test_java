package org.example.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.example.entity.User;
import org.example.event.UserLoginEvent;
import org.example.service.SysUserService;
import org.example.utils.JwtUtils;
import org.example.utils.RedisUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * AuthController 登录/登出逻辑测试
 * <p>
 * 纯 Mockito 测试，不启动 Spring 容器，重点覆盖登录流程的各个分支，
 * 尤其是「何时发布登录事件」这个容易出错的地方。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("AuthController 登录测试")
class AuthControllerTest {

    @Mock
    private JwtUtils jwtUtils;

    @Mock
    private RedisUtils redisUtils;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @Mock
    private SysUserService sysUserService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private AuthController authController;

    // ==================== 辅助方法 ====================

    private User buildUser() {
        User user = new User();
        user.setId(1L);
        user.setUsername("zhangsan");
        user.setPassword("$2a$10$hashedPassword");
        user.setEmail("zs@example.com");
        user.setPhone("13800000000");
        user.setStatus(1);
        return user;
    }

    private Map<String, String> loginRequest(String username, String password) {
        Map<String, String> req = new HashMap<>();
        req.put("username", username);
        req.put("password", password);
        return req;
    }

    /** 用 Mockito 造一个只关心 getHeader 的请求对象 */
    private HttpServletRequest requestWithAuth(String authorizationHeader) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("Authorization")).thenReturn(authorizationHeader);
        return request;
    }

    // ==================== 登录成功 ====================

    @Nested
    @DisplayName("登录成功")
    class Success {

        @Test
        @DisplayName("应生成 token、写入 Redis 并返回成功")
        void shouldLoginSuccessfully() {
            User user = buildUser();
            when(sysUserService.getUserByUsername("zhangsan")).thenReturn(user);
            when(passwordEncoder.matches("123456", user.getPassword())).thenReturn(true);
            when(jwtUtils.generateToken("zhangsan")).thenReturn("jwt-token");

            var result = authController.login(loginRequest("zhangsan", "123456"));

            assertThat(result.getCode()).isEqualTo(200);
            assertThat(result.getMessage()).isEqualTo("登陆成功");
            assertThat(result.getData()).containsEntry("token", "jwt-token");

            // token 必须以 auth:token:{username} 为 key 写入 Redis，有效期 1 小时
            verify(redisUtils).set(eq("auth:token:zhangsan"), eq("jwt-token"),
                    eq(3600L), eq(TimeUnit.SECONDS));
        }

        @Test
        @DisplayName("登录成功时必须发布 UserLoginEvent")
        void shouldPublishLoginEvent() {
            User user = buildUser();
            when(sysUserService.getUserByUsername("zhangsan")).thenReturn(user);
            when(passwordEncoder.matches("123456", user.getPassword())).thenReturn(true);
            when(jwtUtils.generateToken("zhangsan")).thenReturn("jwt-token");

            authController.login(loginRequest("zhangsan", "123456"));

            ArgumentCaptor<UserLoginEvent> captor = ArgumentCaptor.forClass(UserLoginEvent.class);
            verify(eventPublisher).publishEvent(captor.capture());

            UserLoginEvent event = captor.getValue();
            assertThat(event.getUserId()).isEqualTo(1L);
            assertThat(event.getUsername()).isEqualTo("zhangsan");
            assertThat(event.getEmail()).isEqualTo("zs@example.com");
            assertThat(event.getPhone()).isEqualTo("13800000000");
        }
    }

    // ==================== 登录失败 ====================

    @Nested
    @DisplayName("登录失败")
    class Failure {

        @Test
        @DisplayName("用户不存在时应返回错误，且不生成 token、不发事件")
        void shouldFailWhenUserNotFound() {
            when(sysUserService.getUserByUsername("nobody")).thenReturn(null);

            var result = authController.login(loginRequest("nobody", "123456"));

            assertThat(result.getCode()).isNotEqualTo(200);
            assertThat(result.getMessage()).isEqualTo("用户或密码错误");

            verify(jwtUtils, never()).generateToken(anyString());
            verify(eventPublisher, never()).publishEvent(any());
            // RedisUtils.set 有多个重载，用 verifyNoInteractions 更稳妥
            verifyNoInteractions(redisUtils);
        }

        @Test
        @DisplayName("密码错误时应返回错误，且不生成 token、不发事件")
        void shouldFailWhenPasswordWrong() {
            User user = buildUser();
            when(sysUserService.getUserByUsername("zhangsan")).thenReturn(user);
            when(passwordEncoder.matches("wrong", user.getPassword())).thenReturn(false);

            var result = authController.login(loginRequest("zhangsan", "wrong"));

            assertThat(result.getMessage()).isEqualTo("用户或密码错误");

            verify(jwtUtils, never()).generateToken(anyString());
            verify(eventPublisher, never()).publishEvent(any());
            // RedisUtils.set 有多个重载，用 verifyNoInteractions 更稳妥
            verifyNoInteractions(redisUtils);
        }

        @Test
        @DisplayName("用户不存在和密码错误应返回相同提示（防止账号枚举）")
        void shouldNotRevealWhichPartFailed() {
            when(sysUserService.getUserByUsername("ghost")).thenReturn(null);
            var notFound = authController.login(loginRequest("ghost", "123456"));

            User user = buildUser();
            when(sysUserService.getUserByUsername("zhangsan")).thenReturn(user);
            when(passwordEncoder.matches("bad", user.getPassword())).thenReturn(false);
            var wrongPwd = authController.login(loginRequest("zhangsan", "bad"));

            assertThat(notFound.getMessage()).isEqualTo(wrongPwd.getMessage());
        }
    }

    // ==================== 登出 ====================

    @Nested
    @DisplayName("登出")
    class Logout {

        @Test
        @DisplayName("应删除 Redis 中对应的 token")
        void shouldDeleteToken() {
            when(jwtUtils.getUsernameFromToken("valid-token")).thenReturn("zhangsan");

            var result = authController.logout(requestWithAuth("Bearer valid-token"));

            assertThat(result.getCode()).isEqualTo(200);
            verify(redisUtils).delete("auth:token:zhangsan");
        }

        @Test
        @DisplayName("没有 Authorization 头时也应正常返回")
        void shouldSucceedWithoutHeader() {
            var result = authController.logout(requestWithAuth(null));

            assertThat(result.getCode()).isEqualTo(200);
            verify(redisUtils, never()).delete(anyString());
        }

        @Test
        @DisplayName("token 解析失败时不应抛异常，仍返回成功")
        void shouldSwallowParseError() {
            when(jwtUtils.getUsernameFromToken("bad-token"))
                    .thenThrow(new IllegalArgumentException("非法 token"));

            var result = authController.logout(requestWithAuth("Bearer bad-token"));

            assertThat(result.getCode()).isEqualTo(200);
            verify(redisUtils, never()).delete(anyString());
        }

        @Test
        @DisplayName("Authorization 不是 Bearer 开头时应忽略")
        void shouldIgnoreNonBearerHeader() {
            var result = authController.logout(requestWithAuth("Basic dXNlcjpwYXNz"));

            assertThat(result.getCode()).isEqualTo(200);
            verify(jwtUtils, never()).getUsernameFromToken(anyString());
            verify(redisUtils, never()).delete(anyString());
        }
    }
}
