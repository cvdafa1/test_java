package org.example.DTO;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 请求参数校验测试
 * <p>
 * 直接用 Bean Validation 校验器验证 DTO 上的注解是否按预期生效，
 * 不经过 Spring MVC，测的是「规则本身」而不是「规则有没有被触发」。
 */
@DisplayName("请求参数校验测试")
class ValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        if (factory != null) {
            factory.close();
        }
    }

    // ==================== 辅助方法 ====================

    /** 合法的新增请求 */
    private UserCreateDTO validCreate() {
        UserCreateDTO dto = new UserCreateDTO();
        dto.setUserNo("U20261210001");
        dto.setUsername("zhangsan");
        dto.setPassword("123456");
        dto.setNickname("张三");
        dto.setEmail("zs@example.com");
        dto.setPhone("13800000000");
        dto.setStatus(1);
        return dto;
    }

    /** 提取所有违反约束的字段名 */
    private Set<String> invalidFields(Object bean) {
        return validator.validate(bean).stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }

    /** 某个字段上是否有指定提示语 */
    private boolean hasMessage(Object bean, String field, String messagePart) {
        return validator.validate(bean).stream()
                .filter(v -> v.getPropertyPath().toString().equals(field))
                .map(ConstraintViolation::getMessage)
                .anyMatch(m -> m.contains(messagePart));
    }

    // ==================== 新增请求 ====================

    @Nested
    @DisplayName("UserCreateDTO 新增请求")
    class UserCreateValidation {

        @Test
        @DisplayName("完整合法的数据应校验通过")
        void shouldPassWhenAllValid() {
            assertThat(validator.validate(validCreate())).isEmpty();
        }

        @Test
        @DisplayName("username 为空时应报错")
        void shouldRejectBlankUsername() {
            UserCreateDTO dto = validCreate();
            dto.setUsername("");
            assertThat(invalidFields(dto)).contains("username");
        }

        @Test
        @DisplayName("username 为 null 时应报错")
        void shouldRejectNullUsername() {
            UserCreateDTO dto = validCreate();
            dto.setUsername(null);
            assertThat(invalidFields(dto)).contains("username");
            assertThat(hasMessage(dto, "username", "不能为空")).isTrue();
        }

        @Test
        @DisplayName("username 超过 50 字符应报错")
        void shouldRejectTooLongUsername() {
            UserCreateDTO dto = validCreate();
            dto.setUsername("a".repeat(51));
            assertThat(invalidFields(dto)).contains("username");
        }

        @Test
        @DisplayName("password 为空时应报错")
        void shouldRejectBlankPassword() {
            UserCreateDTO dto = validCreate();
            dto.setPassword("");
            assertThat(invalidFields(dto)).contains("password");
        }

        @Test
        @DisplayName("password 少于 6 位应报错")
        void shouldRejectShortPassword() {
            UserCreateDTO dto = validCreate();
            dto.setPassword("12345");
            assertThat(hasMessage(dto, "password", "6-64")).isTrue();
        }

        @Test
        @DisplayName("password 超过 64 位应报错")
        void shouldRejectTooLongPassword() {
            UserCreateDTO dto = validCreate();
            dto.setPassword("a".repeat(65));
            assertThat(invalidFields(dto)).contains("password");
        }

        @Test
        @DisplayName("userNo 为空时应报错")
        void shouldRejectBlankUserNo() {
            UserCreateDTO dto = validCreate();
            dto.setUserNo("");
            assertThat(invalidFields(dto)).contains("userNo");
        }

        @Test
        @DisplayName("userNo 超过 20 字符应报错")
        void shouldRejectTooLongUserNo() {
            UserCreateDTO dto = validCreate();
            dto.setUserNo("U".repeat(21));
            assertThat(invalidFields(dto)).contains("userNo");
        }

        @Test
        @DisplayName("邮箱格式非法时应报错")
        void shouldRejectInvalidEmail() {
            UserCreateDTO dto = validCreate();
            dto.setEmail("not-an-email");
            assertThat(hasMessage(dto, "email", "邮箱格式")).isTrue();
        }

        @Test
        @DisplayName("邮箱为空时应通过（非必填）")
        void shouldPassWhenEmailNull() {
            UserCreateDTO dto = validCreate();
            dto.setEmail(null);
            assertThat(invalidFields(dto)).doesNotContain("email");
        }

        @Test
        @DisplayName("手机号格式非法时应报错")
        void shouldRejectInvalidPhone() {
            UserCreateDTO dto = validCreate();
            dto.setPhone("12345");
            assertThat(hasMessage(dto, "phone", "手机号格式")).isTrue();
        }

        @Test
        @DisplayName("手机号为空串时应通过（正则允许空）")
        void shouldPassWhenPhoneEmpty() {
            UserCreateDTO dto = validCreate();
            dto.setPhone("");
            assertThat(invalidFields(dto)).doesNotContain("phone");
        }

        @Test
        @DisplayName("可选字段全为 null 时也应通过")
        void shouldPassWithOnlyRequiredFields() {
            UserCreateDTO dto = new UserCreateDTO();
            dto.setUserNo("U001");
            dto.setUsername("zs");
            dto.setPassword("123456");
            assertThat(validator.validate(dto)).isEmpty();
        }

        @Test
        @DisplayName("多个字段同时非法时应全部报出")
        void shouldReportAllErrors() {
            UserCreateDTO dto = new UserCreateDTO();
            dto.setUsername("");
            dto.setPassword("1");
            dto.setUserNo(null);
            dto.setEmail("bad");

            Set<String> fields = invalidFields(dto);
            assertThat(fields).contains("username", "password", "userNo", "email");
        }
    }

    // ==================== 更新请求 ====================

    @Nested
    @DisplayName("UserUpdateDTO 更新请求")
    class UserUpdateValidation {

        private UserUpdateDTO validUpdate() {
            UserUpdateDTO dto = new UserUpdateDTO();
            dto.setId(1L);
            dto.setNickname("新昵称");
            return dto;
        }

        @Test
        @DisplayName("只传 id 应校验通过（其余字段都可选）")
        void shouldPassWithOnlyId() {
            UserUpdateDTO dto = new UserUpdateDTO();
            dto.setId(1L);
            assertThat(validator.validate(dto)).isEmpty();
        }

        @Test
        @DisplayName("id 为 null 时应报错")
        void shouldRejectNullId() {
            UserUpdateDTO dto = validUpdate();
            dto.setId(null);
            assertThat(hasMessage(dto, "id", "不能为空")).isTrue();
        }

        @Test
        @DisplayName("password 为空串时应通过（表示不修改密码）")
        void shouldPassWhenPasswordEmpty() {
            UserUpdateDTO dto = validUpdate();
            dto.setPassword("");
            assertThat(invalidFields(dto)).doesNotContain("password");
        }

        @Test
        @DisplayName("password 少于 6 位应报错")
        void shouldRejectShortPassword() {
            UserUpdateDTO dto = validUpdate();
            dto.setPassword("123");
            assertThat(invalidFields(dto)).contains("password");
        }

        @Test
        @DisplayName("邮箱非法时应报错")
        void shouldRejectInvalidEmail() {
            UserUpdateDTO dto = validUpdate();
            dto.setEmail("bad");
            assertThat(invalidFields(dto)).contains("email");
        }
    }

    // ==================== 分页查询参数 ====================

    @Nested
    @DisplayName("PageQuery 分页参数")
    class PageQueryValidation {

        @Test
        @DisplayName("默认值应为 page=0, size=10, 按 createTime 降序")
        void shouldUseDefaultPageable() {
            UserPageQuery query = new UserPageQuery();

            var pageable = query.toPageable();

            assertThat(pageable.getPageNumber()).isZero();
            assertThat(pageable.getPageSize()).isEqualTo(10);
            assertThat(pageable.getSort().getOrderFor("createTime")).isNotNull();
        }

        @Test
        @DisplayName("size 超过上限时应被截断到 100")
        void shouldCapSizeAt100() {
            UserPageQuery query = new UserPageQuery();
            query.setSize(9999);

            assertThat(query.toPageable().getPageSize()).isEqualTo(100);
        }

        @Test
        @DisplayName("size 为负数时应回退到默认 10")
        void shouldFallbackWhenSizeNegative() {
            UserPageQuery query = new UserPageQuery();
            query.setSize(-5);

            assertThat(query.toPageable().getPageSize()).isEqualTo(10);
        }

        @Test
        @DisplayName("page 为负数时应回退到 0")
        void shouldFallbackWhenPageNegative() {
            UserPageQuery query = new UserPageQuery();
            query.setPage(-1);

            assertThat(query.toPageable().getPageNumber()).isZero();
        }

        @Test
        @DisplayName("非法排序字段应抛 IllegalArgumentException（防注入）")
        void shouldRejectUnsupportedSortField() {
            UserPageQuery query = new UserPageQuery();
            query.setSort("password");

            org.assertj.core.api.Assertions
                    .assertThatThrownBy(query::toPageable)
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("不支持的排序字段");
        }

        @Test
        @DisplayName("方向非法时应抛异常")
        void shouldRejectInvalidDirection() {
            UserPageQuery query = new UserPageQuery();
            query.setDirection("upward");

            org.assertj.core.api.Assertions
                    .assertThatThrownBy(query::toPageable)
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("asc 或 desc");
        }

        @Test
        @DisplayName("WhiteList 内的排序字段应被接受")
        void shouldAcceptWhitelistedSortField() {
            UserPageQuery query = new UserPageQuery();
            query.setSort("userNo");
            query.setDirection("asc");

            var pageable = query.toPageable();

            var order = pageable.getSort().getOrderFor("userNo");
            assertThat(order).isNotNull();
            assertThat(order.isAscending()).isTrue();
        }
    }
}
