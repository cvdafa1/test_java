package org.example.controller;

import org.example.DTO.UserCreateDTO;
import org.example.DTO.UserUpdateDTO;
import org.example.VO.UserVO;
import org.example.exception.BusinessException;
import org.example.exception.GlobalExceptionHandler;
import org.example.service.SysUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * SysUserController 接口层测试
 * <p>
 * 使用 MockMvc 的 standaloneSetup：只注册这一个 Controller 和异常处理器，
 * 不启动 Spring 容器、不连数据库和 Redis，执行速度快。
 * 验证的是 Controller 自身的行为——路由、参数绑定、参数校验、JSON 序列化、异常转换。
 */
@DisplayName("SysUserController 接口测试")
class SysUserControllerTest {

    private SysUserService sysUserService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        sysUserService = mock(SysUserService.class);
        SysUserController controller = new SysUserController(sysUserService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                // 把全局异常处理器挂上，否则 BusinessException 会直接抛出来
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private UserVO sampleVO() {
        return UserVO.builder()
                .userNo("U20261210001")
                .username("zhangsan")
                .nickname("张三")
                .email("zs@example.com")
                .phone("13800000000")
                .status(1)
                .build();
    }

    // ==================== 新增 ====================

    @Nested
    @DisplayName("POST /sys/user 新增用户")
    class Create {

        @Test
        @DisplayName("合法请求应返回 code=200 且回显用户信息")
        void shouldReturnSuccess() throws Exception {
            when(sysUserService.saveUser(any(UserCreateDTO.class))).thenReturn(sampleVO());

            String body = """
                    {
                      "userNo": "U20261210001",
                      "username": "zhangsan",
                      "password": "123456",
                      "nickname": "张三",
                      "email": "zs@example.com",
                      "phone": "13800000000"
                    }
                    """;

            mockMvc.perform(post("/sys/user")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.username").value("zhangsan"))
                    .andExpect(jsonPath("$.data.userNo").value("U20261210001"));
        }

        @Test
        @DisplayName("响应中绝不能出现 password 字段")
        void shouldNotLeakPassword() throws Exception {
            when(sysUserService.saveUser(any(UserCreateDTO.class))).thenReturn(sampleVO());

            String body = """
                    {"userNo":"U001","username":"zhangsan","password":"123456"}
                    """;

            mockMvc.perform(post("/sys/user")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    // UserVO 里根本没有 password 字段，这里断言 JSON 里也不存在
                    .andExpect(jsonPath("$.data.password").doesNotExist());
        }

        @Test
        @DisplayName("缺少 username 时应被参数校验拦截，返回 400")
        void shouldRejectWhenUsernameBlank() throws Exception {
            String body = """
                    {"userNo":"U001","password":"123456"}
                    """;

            mockMvc.perform(post("/sys/user")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));

            // 校验失败时，业务方法不应该被调用
            verify(sysUserService, never()).saveUser(any());
        }

        @Test
        @DisplayName("邮箱格式非法时应被拦截")
        void shouldRejectInvalidEmail() throws Exception {
            String body = """
                    {"userNo":"U001","username":"zs","password":"123456","email":"not-an-email"}
                    """;

            mockMvc.perform(post("/sys/user")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(jsonPath("$.code").value(400));

            verify(sysUserService, never()).saveUser(any());
        }

        @Test
        @DisplayName("密码太短时应被拦截")
        void shouldRejectShortPassword() throws Exception {
            String body = """
                    {"userNo":"U001","username":"zs","password":"123"}
                    """;

            mockMvc.perform(post("/sys/user")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(jsonPath("$.code").value(400));

            verify(sysUserService, never()).saveUser(any());
        }

        @Test
        @DisplayName("Service 抛 BusinessException 时应转成错误响应")
        void shouldHandleBusinessException() throws Exception {
            when(sysUserService.saveUser(any(UserCreateDTO.class)))
                    .thenThrow(new BusinessException("用户名已存在"));

            String body = """
                    {"userNo":"U001","username":"zhangsan","password":"123456"}
                    """;

            mockMvc.perform(post("/sys/user")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(jsonPath("$.code").value(400))
                    .andExpect(jsonPath("$.message").value("用户名已存在"));
        }
    }

    // ==================== 更新 ====================

    @Nested
    @DisplayName("PUT /sys/user 更新用户")
    class Update {

        @Test
        @DisplayName("合法请求应返回 200")
        void shouldReturnSuccess() throws Exception {
            when(sysUserService.updateUser(any(UserUpdateDTO.class))).thenReturn(sampleVO());

            String body = """
                    {"id":1,"nickname":"新昵称"}
                    """;

            mockMvc.perform(put("/sys/user")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.username").value("zhangsan"));
        }

        @Test
        @DisplayName("password 传空串时应放行（表示不修改密码）")
        void shouldAllowEmptyPassword() throws Exception {
            when(sysUserService.updateUser(any(UserUpdateDTO.class))).thenReturn(sampleVO());

            String body = """
                    {"id":1,"password":"","nickname":"新昵称"}
                    """;

            mockMvc.perform(put("/sys/user")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(jsonPath("$.code").value(200));

            verify(sysUserService).updateUser(any(UserUpdateDTO.class));
        }

        @Test
        @DisplayName("缺少 id 时应被拦截（@NotNull）")
        void shouldRejectWhenIdMissing() throws Exception {
            String body = """
                    {"nickname":"新昵称"}
                    """;

            mockMvc.perform(put("/sys/user")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(jsonPath("$.code").value(400));

            verify(sysUserService, never()).updateUser(any());
        }
    }

    // ==================== 删除 ====================

    @Nested
    @DisplayName("DELETE /sys/user 删除用户")
    class Delete {

        @Test
        @DisplayName("应把 id 列表传给 Service 并返回成功")
        void shouldDeleteAndReturnSuccess() throws Exception {
            mockMvc.perform(delete("/sys/user")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("[1,2,3]"))
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.message").value("删除成功"));

            verify(sysUserService).deleteUser(List.of(1L, 2L, 3L));
        }
    }
}
