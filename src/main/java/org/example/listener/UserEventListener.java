package org.example.listener;



import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.event.UserLoginEvent;
import org.example.service.AuditLogService;
import org.example.service.NotifyService;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class UserEventListener {

    private final NotifyService notifyService;
    private final AuditLogService auditLogService;

    /**
     * 监听用户登录
     */
    @Async("asyncExecutor") // 加了这个就是异步监听， 不加这个就是同步
    @EventListener // 事件触发就执行
//    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT) // 事务执行提交完后才执行
    public void onUserLogin(UserLoginEvent event) {
        // 基类字段：event.getOccurTime()、event.getTraceId()
        log.info("【{}】userId={}, traceId={}, 发生时间={}",
                event.getEventName(), event.getUserId(),
                event.getTraceId(), event.getOccurTime());

        notifyService.sendWelcomeEmail(event.getEmail(), event.getUsername());

        Map<String, Object> detail = new HashMap<>();
        detail.put("email", event.getEmail());
        detail.put("phone", event.getPhone());
//        auditLogService.record("login", event.getUserId(), detail);
    }


}
