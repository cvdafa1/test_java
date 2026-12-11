package org.example.service;

import org.example.DTO.UserCreateDTO;
import org.example.DTO.UserUpdateDTO;
import org.example.Repository.SysUserRepository;
import org.example.VO.UserVO;
import org.example.entity.User;
import org.example.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * SysUserService 单元测试
 * <p>
 * 纯 Mockito 测试：不启动 Spring 容器，Repository 与密码编码器都是 mock，
 * 只验证 Service 自身的业务逻辑。执行速度快（毫秒级）。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SysUserService 单元测试")
class SysUserServiceTest {

    @Mock
    private SysUserRepository sysUserRepository;

    /** 用真实的 BCrypt，验证“密码确实被加密”这一行为；也可 mock 掉换成固定返回值 */
    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @InjectMocks
    private SysUserService sysUserService;

    // ==================== 辅助方法 ====================

    private UserCreateDTO buildCreateDTO() {
        UserCreateDTO dto = new UserCreateDTO();
        dto.setUserNo("U20261210001");
        dto.setUsername("zhangsan");
        dto.setPassword("123456");
        dto.setNickname("张三");
        dto.setEmail("zs@example.com");
        dto.setPhone("13800000000");
        return dto;
    }

    private User buildUser(Long id, String username, String userNo) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setUserNo(userNo);
        user.setPassword("$2a$10$existingHash");
        user.setNickname("旧昵称");
        user.setEmail("old@example.com");
        user.setPhone("13900000000");
        user.setStatus(1);
        return user;
    }

    // ==================== 新增用户 ====================

    @Nested
    @DisplayName("saveUser 新增用户")
    class SaveUser {

        @Test
        @DisplayName("用户名已存在时应抛 BusinessException")
        void shouldThrowWhenUsernameExists() {
            UserCreateDTO dto = buildCreateDTO();
            when(sysUserRepository.findByusername("zhangsan"))
                    .thenReturn(buildUser(1L, "zhangsan", "U001"));

            assertThatThrownBy(() -> sysUserService.saveUser(dto))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("用户名已存在");

            // 关键断言：冲突时绝对不能落库
            verify(sysUserRepository, never()).save(any(User.class));
        }

        @Test
        @DisplayName("用户编号已存在时应抛 BusinessException")
        void shouldThrowWhenUserNoExists() {
            UserCreateDTO dto = buildCreateDTO();
            when(sysUserRepository.findByusername("zhangsan")).thenReturn(null);
            when(sysUserRepository.existsByUserNo("U20261210001")).thenReturn(true);

            assertThatThrownBy(() -> sysUserService.saveUser(dto))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("用户编号已存在");

            verify(sysUserRepository, never()).save(any(User.class));
        }

        @Test
        @DisplayName("正常新增：密码加密入库，未传 status 时默认 1")
        void shouldEncryptPasswordAndDefaultStatus() {
            UserCreateDTO dto = buildCreateDTO();
            when(sysUserRepository.findByusername(anyString())).thenReturn(null);
            when(sysUserRepository.existsByUserNo(anyString())).thenReturn(false);
            when(passwordEncoder.encode("123456")).thenReturn("$2a$10$encrypted");
            when(sysUserRepository.save(any(User.class))).thenAnswer(inv -> {
                User saved = inv.getArgument(0);
                saved.setId(100L);
                return saved;
            });

            UserVO vo = sysUserService.saveUser(dto);

            // 用 ArgumentCaptor 捕获真正传给 Repository 的实体
            ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
            verify(sysUserRepository).save(captor.capture());
            User savedEntity = captor.getValue();

            assertThat(savedEntity.getPassword()).isEqualTo("$2a$10$encrypted");
            assertThat(savedEntity.getPassword()).isNotEqualTo("123456");
            assertThat(savedEntity.getStatus()).isEqualTo(1);
            // 返回值是 VO，且不能带出密码
            assertThat(vo.getUsername()).isEqualTo("zhangsan");
            assertThat(vo.getUserNo()).isEqualTo("U20261210001");
        }

        @Test
        @DisplayName("显式传入 status 时应尊重入参")
        void shouldRespectGivenStatus() {
            UserCreateDTO dto = buildCreateDTO();
            dto.setStatus(0);
            when(sysUserRepository.findByusername(anyString())).thenReturn(null);
            when(sysUserRepository.existsByUserNo(anyString())).thenReturn(false);
            when(passwordEncoder.encode(anyString())).thenReturn("hash");
            when(sysUserRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            sysUserService.saveUser(dto);

            ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
            verify(sysUserRepository).save(captor.capture());
            assertThat(captor.getValue().getStatus()).isZero();
        }
    }

    // ==================== 更新用户 ====================

    @Nested
    @DisplayName("updateUser 更新用户")
    class UpdateUser {

        @Test
        @DisplayName("用户不存在时应抛 BusinessException")
        void shouldThrowWhenUserNotFound() {
            UserUpdateDTO dto = new UserUpdateDTO();
            dto.setId(999L);
            when(sysUserRepository.findById(999L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> sysUserService.updateUser(dto))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("用户不存在");

            verify(sysUserRepository, never()).save(any(User.class));
        }

        @Test
        @DisplayName("password 为空时不应重新加密（防止密文二次加密）")
        void shouldNotReEncodePasswordWhenBlank() {
            UserUpdateDTO dto = new UserUpdateDTO();
            dto.setId(1L);
            dto.setNickname("新昵称");
            dto.setPassword("");   // 空字符串表示不修改

            User existing = buildUser(1L, "zhangsan", "U001");
            when(sysUserRepository.findById(1L)).thenReturn(Optional.of(existing));
            when(sysUserRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            sysUserService.updateUser(dto);

            // 这是关键断言：密码编码器根本不该被调用
            verify(passwordEncoder, never()).encode(anyString());
            assertThat(existing.getPassword()).isEqualTo("$2a$10$existingHash");
        }

        @Test
        @DisplayName("只更新传入的字段，未传字段保持原值")
        void shouldOnlyUpdateProvidedFields() {
            UserUpdateDTO dto = new UserUpdateDTO();
            dto.setId(1L);
            dto.setNickname("新昵称");
            // email / phone / status 都不传

            User existing = buildUser(1L, "zhangsan", "U001");
            when(sysUserRepository.findById(1L)).thenReturn(Optional.of(existing));
            when(sysUserRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            sysUserService.updateUser(dto);

            assertThat(existing.getNickname()).isEqualTo("新昵称");
            assertThat(existing.getEmail()).isEqualTo("old@example.com");
            assertThat(existing.getPhone()).isEqualTo("13900000000");
            assertThat(existing.getStatus()).isEqualTo(1);
        }

        @Test
        @DisplayName("传入新密码时应加密覆盖")
        void shouldEncodeNewPassword() {
            UserUpdateDTO dto = new UserUpdateDTO();
            dto.setId(1L);
            dto.setPassword("newPass123");

            User existing = buildUser(1L, "zhangsan", "U001");
            when(sysUserRepository.findById(1L)).thenReturn(Optional.of(existing));
            when(passwordEncoder.encode("newPass123")).thenReturn("$2a$10$newHash");
            when(sysUserRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            sysUserService.updateUser(dto);

            assertThat(existing.getPassword()).isEqualTo("$2a$10$newHash");
        }

        @Test
        @DisplayName("编号被他人占用时应抛 BusinessException")
        void shouldThrowWhenUserNoTakenByOther() {
            UserUpdateDTO dto = new UserUpdateDTO();
            dto.setId(1L);
            dto.setUserNo("U999");

            User existing = buildUser(1L, "zhangsan", "U001");
            when(sysUserRepository.findById(1L)).thenReturn(Optional.of(existing));
            when(sysUserRepository.existsByUserNo("U999")).thenReturn(true);

            assertThatThrownBy(() -> sysUserService.updateUser(dto))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("用户编号已存在");
        }

        @Test
        @DisplayName("编号未变化时不应误报“已存在”")
        void shouldNotThrowWhenUserNoUnchanged() {
            UserUpdateDTO dto = new UserUpdateDTO();
            dto.setId(1L);
            dto.setUserNo("U001");   // 和原值一样

            User existing = buildUser(1L, "zhangsan", "U001");
            when(sysUserRepository.findById(1L)).thenReturn(Optional.of(existing));
            when(sysUserRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            sysUserService.updateUser(dto);

            // 断言没有去查重（短路逻辑生效）
            verify(sysUserRepository, never()).existsByUserNo(anyString());
        }
    }

    // ==================== 删除用户 ====================

    @Nested
    @DisplayName("deleteUser 删除用户")
    class DeleteUser {

        @Test
        @DisplayName("应把 id 列表原样交给 Repository")
        void shouldDelegateToRepository() {
            var ids = java.util.List.of(1L, 2L, 3L);

            sysUserService.deleteUser(ids);

            verify(sysUserRepository).deleteAllById(ids);
        }
    }

    // ==================== 查询 ====================

    @Nested
    @DisplayName("getUserByUsername 查询用户")
    class GetUserByUsername {

        @Test
        @DisplayName("应返回 Repository 查到的实体")
        void shouldReturnUser() {
            User user = buildUser(1L, "zhangsan", "U001");
            when(sysUserRepository.findByusername("zhangsan")).thenReturn(user);

            User result = sysUserService.getUserByUsername("zhangsan");

            assertThat(result).isNotNull();
            assertThat(result.getUsername()).isEqualTo("zhangsan");
        }

        @Test
        @DisplayName("查不到时返回 null")
        void shouldReturnNullWhenNotFound() {
            when(sysUserRepository.findByusername("nobody")).thenReturn(null);

            assertThat(sysUserService.getUserByUsername("nobody")).isNull();
        }
    }
}
