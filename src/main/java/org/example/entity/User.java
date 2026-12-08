package org.example.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Table(name = "sys_user", indexes = {
        @Index(name = "uk_user_no",   columnList = "userNo", unique = true),
        @Index(name = "uk_username",  columnList = "username", unique = true)
})
@Data
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;              // ① 内部主键：外键、JOIN、权限表关联全用它

    @Column(nullable = false, unique = true, length = 20)
    private String userNo;        // ② 对外编号：U202612080001，接口/页面展示

    @Column(nullable = false, unique = true, length = 50)
    private String username;      // ③ 登录账号：登录用，不该出现在 URL 里

    private String password;      // 只存 BCrypt 密文
    private String nickname;
    private String email;
    private String phone;
    private Integer status;       // 0禁用 1正常
    private LocalDateTime createTime;

    @PrePersist
    void onCreate() {
        if (createTime == null) createTime = LocalDateTime.now();
    }
}
