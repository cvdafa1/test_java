package org.example.service;


import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class NotifyService {

    /**
     * 发送欢迎邮件
     */
    @Async("asyncExecutor")
    public void sendWelcomeEmail(String email, String username) {
        try {
            Thread.sleep(3000);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        log.info("【邮件】发送欢迎邮件 → to={}, username={}, thread={}",
                email, username, Thread.currentThread().getName());
        // 生产环境：调用 JavaMailSender
        // MimeMessage message = mailSender.createMimeMessage();
        // ...
        // mailSender.send(message);
    }

    /**
     * 发送安全提醒（改密、异地登录等场景复用）
     */
    @Async("asyncExecutor")
    public void sendSecurityAlert(Long userId, String alertType) {
        log.info("【通知】发送安全提醒 → userId={}, type={}, thread={}",
                userId, alertType, Thread.currentThread().getName());
    }

    /**
     * 发送短信（通用方法，验证码/通知/营销 复用）
     */
    @Async("asyncExecutor")
    public void sendSms(String phone, String content) {
        log.info("【短信】发送短信 → phone={}, content={}, thread={}",
                phone, content, Thread.currentThread().getName());
        // 生产环境：调用阿里云/腾讯云 SMS SDK
    }
}