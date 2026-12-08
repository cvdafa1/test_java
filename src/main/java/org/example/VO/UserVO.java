package org.example.VO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserVO {
    private String userNo;
    private String username;
    private String nickname;
    private String email;
    private String phone;
    private Integer status;       // 0禁用 1正常
    private LocalDateTime createTime;
}