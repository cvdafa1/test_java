package org.example.event;


import lombok.Getter;
import org.slf4j.MDC;
import org.springframework.context.ApplicationEvent;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 所有业务事件的基类
 * 统一携带：发生时间、链路追踪ID
 */
@Getter
public abstract class BaseEvent extends ApplicationEvent {

    /** 事件发生时间 */
    private final LocalDateTime occurTime;

    /** 链路追踪ID（从 MDC 中自动获取，方便异步日志串联） */
    private final String traceId;

    public BaseEvent(Object source) {
        super(source);
        this.occurTime = LocalDateTime.now();
        // 自动从当前线程的 MDC 中获取 traceId，如果有的话
        this.traceId = MDC.get("traceId");
    }

    /**
     * 子类可以重写此方法，返回事件的简要描述（用于日志）
     */
    public String getEventName() {
        return this.getClass().getSimpleName();
    }
}
