package com.grimoire.trace.event;

import com.grimoire.trace.context.TraceContext;
import org.springframework.context.ApplicationEvent;

/**
 * @Description 便利基类，继承 {@link ApplicationEvent} 并实现 {@link TraceAwareEvent}，构造时自动捕获当前 traceId。
 * @Author 涵林
 * @Date 2026/4/27 18:00
 **/
public abstract class AbstractTraceAwareEvent extends ApplicationEvent implements TraceAwareEvent {

    private String traceId;

    protected AbstractTraceAwareEvent(Object source) {
        super(source);
        this.traceId = TraceContext.current();
    }

    @Override
    public String getTraceId() {
        return traceId;
    }

    @Override
    public void setTraceId(String traceId) {
        this.traceId = traceId;
    }
}
