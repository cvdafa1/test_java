package org.example.service;



import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
public class AuditLogService {

    /**
     * 记录审计日志（通用方法，所有业务复用）
     *
     * @param action   操作类型，如 REGISTER / CHANGE_PWD / DELETE_ACCOUNT
     * @param userId   用户ID
     * @param detail   扩展信息（可选）
     */
    @Async("asyncExecutor")
    public void record(String action, Long userId, Map<String, Object> detail) {
        log.info("【审计日志】action={}, userId={}, detail={}, time={}, thread={}",
                action, userId, detail, LocalDateTime.now(), Thread.currentThread().getName());

        // 生产环境：写入 Elasticsearch / MongoDB
        // Map<String, Object> logDoc = new HashMap<>();
        // logDoc.put("action", action);
        // logDoc.put("userId", userId);
        // logDoc.put("detail", detail);
        // logDoc.put("timestamp", LocalDateTime.now());
        // elasticsearchTemplate.save(logDoc);
    }

    /**
     * 简化版：不需要扩展信息时调用
     */
    @Async("asyncExecutor")
    public void record(String action, Long userId) {
        record(action, userId, null);
    }
}
