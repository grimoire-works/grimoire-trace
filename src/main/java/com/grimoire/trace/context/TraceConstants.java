package com.grimoire.trace.context;

/**
 * @Description Trace ID 常量定义。
 * @Author 涵林
 * @Date 2026/4/25 17:30
 **/
public final class TraceConstants {

    /**
     * MDC 中存储 traceId 的 key。
     */
    public static final String TRACE_ID_KEY = "traceId";

    /**
     * 默认的 HTTP 请求 header 名。
     */
    public static final String DEFAULT_REQUEST_HEADER = "X-Trace-Id";

    /**
     * 默认的 HTTP 响应 header 名。
     */
    public static final String DEFAULT_RESPONSE_HEADER = "X-Trace-Id";

    private TraceConstants() {
    }
}
