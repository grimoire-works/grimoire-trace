package com.grimoire.trace.filter;

import com.grimoire.trace.context.TraceContext;

/**
 * @Description Servlet Filter 链路追踪公共逻辑工具类。
 * 将读取请求 header、初始化 traceId、写入响应 header、清理等逻辑提取为纯静态方法，
 * 不依赖任何 javax/jakarta Servlet API 类型，供不同版本的 Filter 实现共用。
 * @Author 涵林
 * @Date 2026/5/14 23:00
 **/
public final class ServletFilterHelper {

    private ServletFilterHelper() {
    }

    /**
     * 响应 header 写入回调接口。
     * <p>
     * 由各 Filter 实现提供，用于将 traceId 写入具体的响应对象（如 HttpServletResponse），
     * 使工具方法本身不依赖 Servlet API 类型。
     */
    @FunctionalInterface
    public interface ResponseHeaderWriter {

        /**
         * 将指定值写入响应 header。
         *
         * @param name  header 名
         * @param value header 值
         */
        void writeHeader(String name, String value);
    }

    /**
     * 执行链路追踪核心逻辑：初始化 traceId、可选写入响应 header、执行业务逻辑、清理。
     * <p>
     * 当传入的 traceId 为 null 或空白字符串时，自动生成新的 traceId；
     * 当传入的 traceId 非空时，直接使用该值。
     * 当传入的 traceId 非法（含控制字符等）时，降级生成新的合法 traceId，
     * 避免攻击者通过 HTTP Header 注入污染日志。
     *
     * @param traceId             从请求 header 中读取的 traceId，可能为 null 或空白
     * @param responseHeaderName  写入响应 header 的名称
     * @param writeResponseHeader 是否将 traceId 写入响应 header
     * @param headerWriter        响应 header 写入回调，不能为 null
     * @param chainAction         业务逻辑回调（如 FilterChain.doFilter），不能为 null
     * @throws Exception 业务逻辑回调可能抛出的异常
     */
    public static void processTrace(String traceId,
                                    String responseHeaderName,
                                    boolean writeResponseHeader,
                                    ResponseHeaderWriter headerWriter,
                                    Runnable chainAction) throws Exception {
        String resolvedTraceId;
        if (traceId == null || traceId.isEmpty()) {
            resolvedTraceId = TraceContext.init();
        } else {
            try {
                resolvedTraceId = TraceContext.init(traceId);
            } catch (IllegalArgumentException e) {
                // 非法 traceId（含控制字符、超长等）降级为新生成，避免日志注入
                resolvedTraceId = TraceContext.init();
            }
        }

        if (writeResponseHeader) {
            headerWriter.writeHeader(responseHeaderName, resolvedTraceId);
        }

        try {
            chainAction.run();
        } finally {
            TraceContext.clear();
        }
    }
}
