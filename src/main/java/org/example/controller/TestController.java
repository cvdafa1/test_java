package org.example.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.service.NotifyService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/test")
@Tag(name = "测试相关")
public class TestController {

    private final NotifyService notifyService;

    @GetMapping("/test-concurrency")
    @Operation(summary = "并发测试", description = "测试是否支持并发")
    public String testConcurrency() {
        for (int i = 1; i <= 5; i++) {
            notifyService.sendWelcomeEmail("user" + i + "@test.com", "用户" + i);
        }
        return "5个任务已提交，请查看控制台日志";
    }
}
