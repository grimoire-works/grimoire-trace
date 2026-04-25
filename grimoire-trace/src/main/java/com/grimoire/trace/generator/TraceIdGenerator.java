package com.grimoire.trace.generator;

/**
 * @Description TraceId 生成器接口（策略模式）。用户可实现此接口自定义 ID 生成策略，通过 {@code TraceContext.setGenerator()} 注入。
 * @Author 涵林
 * @Date 2026/4/25 17:30
 **/
@FunctionalInterface
public interface TraceIdGenerator {

    /**
     * 生成一个新的 traceId。
     *
     * @return 不为 null 的 traceId 字符串
     */
    String generate();
}
