package org.example.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新增用户请求体
 * <p>
 * 只暴露允许由客户端写入的字段，避免实体（含 id / createTime / 密码密文）直接暴露给外部。
 */
@Data
public class UserCreateDTO {

    @Schema(description = "对外编号，如 U202612080001", example = "U202612080001")
    @NotBlank(message = "用户编号不能为空")
    @Size(max = 20, message = "用户编号长度不能超过 20")
    private String userNo;

    @Schema(description = "登录账号", example = "zhangsan")
    @NotBlank(message = "用户名不能为空")
    @Size(max = 50, message = "用户名长度不能超过 50")
    private String username;

    @Schema(description = "登录密码（明文，服务端 BCrypt 加密后入库）", example = "123456")
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 64, message = "密码长度需在 6-64 之间")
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

    @Schema(description = "状态：0禁用 1正常，不传默认 1", example = "1")
    private Integer status;
}
