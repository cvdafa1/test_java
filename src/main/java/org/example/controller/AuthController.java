package org.example.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.Repository.SysUserRepository;
import org.example.entity.User;
import org.example.response.Result;
import org.example.service.SysUserService;
import org.example.utils.JwtUtils;
import org.example.utils.RedisUtils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/auth")
@Tag(name = "权限相关", description = "登录/退出登录")
public class AuthController {
    private final JwtUtils jwtUtils;
    private final RedisUtils redisUtils;
    private final BCryptPasswordEncoder passwordEncoder;
    private final SysUserService sysUserService;

    @PostMapping("/login")
    public Result<Map<String, String>> login(@RequestBody Map<String, String> loginRequest) {
        String username = loginRequest.get("username");
        String password = loginRequest.get("password");

//         1. 去数据库查用户 (伪代码)
         User user = sysUserService.getUserByUsername(username);
         if(user == null){
             return Result.error("用户或密码错误");
         }

//         2. 校验密码 (伪代码)
         if (!passwordEncoder.matches(password, user.getPassword())) {
             return Result.error("用户或密码错误");
         }

        // 3. 生成 Token 并返回
        String token = jwtUtils.generateToken(username);
        // 存储token
        redisUtils.set("auth:token:"+ user.getUsername(),  token, 3600, TimeUnit.SECONDS);
        Map<String, String> response = new HashMap<>();
        response.put("token", token);
        return Result.success(response, "登陆成功");
    }

}
