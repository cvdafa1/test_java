package org.example.utils;


import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

@Slf4j
@Component
public class JwtUtils {
    // 生产环境请放在配置文件里，至少 32 个字符
    private static final String SECRET = "ThisIsA32CharacterLongSecretKeyForJwt!";
    private static final SecretKey KEY = Keys.hmacShaKeyFor(SECRET.getBytes());
    // Token 有效期：24小时
    private static final long EXPIRATION = 86400000;

    // 生成 Token
    public String generateToken(String username) {
        return Jwts.builder().subject(username).issuedAt(new Date()).expiration(new Date(System.currentTimeMillis() + EXPIRATION))
                .signWith(KEY)
                .compact();
    }

    // 解析 Token 获取用户名
    public String getUsernameFromToken(String token) {
        Claims claims = Jwts.parser().verifyWith(KEY).build().parseSignedClaims(token).getPayload();
        return claims.getSubject();
    }

    // 校验 Token 是否合法
    public boolean validateToken(String token) {
        try {
            Jwts.parser().verifyWith(KEY).build().parseSignedClaims(token);
            return true;
        } catch (Exception e) {
            log.error("Invalid token provided"+e.getMessage());
            return false;
        }
    }
}