package org.example.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 更新用户请求体
 * <p>
 * 不含 username：登录账号不允许通过此接口修改。
 * password 为可选字段，传空表示不修改密码，避免把已加密的密文二次加密。
 */
@Data
public class UserUpdateDTO {

    @Schema(description = "用户主键 id", example = "1")
    @NotNull(message = "用户 id 不能为空")
    private Long id;

    @Schema(description = "对外编号，如 U202612080001", example = "U202612080001")
    @Size(max = 20, message = "用户编号长度不能超过 20")
    private String userNo;

    @Schema(description = "新密码（明文，不传或传空表示不修改）", example = "")
    @Pattern(regexp = "^$|^.{6,64}$", message = "密码长度需在 6-64 之间（留空表示不修改）")
    private String password;

    @Schema(description = "昵称", example = "张三")
    @Size(max = 50, message = "昵称长度不能超过 50")
    private String nickname;

    @Schema(description = "邮箱", example = "zhangsan@example.com")
    @Email(message = "邮箱格式不正确")
    @Size(max = 100, message = "邮箱长度不能超过 100")
    private String email;

    @Schema(description = "手机号", example = "13800000000")
    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    @Schema(description = "状态：0禁用 1正常", example = "1")
    private Integer status;
}
