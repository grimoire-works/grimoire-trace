package com.grimoire.trace.generator;

import java.util.UUID;

/**
 * @Description 基于 UUID 的 traceId 生成器（默认实现）。生成 32 位小写无横线十六进制字符串。
 * @Author 涵林
 * @Date 2026/4/25 17:30
 **/
public class UuidTraceIdGenerator implements TraceIdGenerator {

    @Override
    public String generate() {
        return UUID.randomUUID().toString().toLowerCase().replace("-", "");
    }
}
