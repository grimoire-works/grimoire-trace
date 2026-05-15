package com.grimoire.trace.event;

/**
 * @Description 标识可携带 traceId 的事件。实现此接口的事件类可自动与 {@link com.grimoire.trace.aspect.TraceIdAspect} 集成。
 * @Author 涵林
 * @Date 2026/4/27 18:00
 **/
public interface TraceAwareEvent {

    /**
     * 获取事件携带的 traceId。
     *
     * @return traceId，可能为 null
     */
    String getTraceId();

    /**
     * 设置 traceId。
     *
     * @param traceId 要设置的 traceId
     */
    void setTraceId(String traceId);
}
