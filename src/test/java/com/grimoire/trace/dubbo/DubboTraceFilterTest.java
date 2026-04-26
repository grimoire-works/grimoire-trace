package com.grimoire.trace.dubbo;

import com.grimoire.trace.context.TraceConstants;
import com.grimoire.trace.context.TraceContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DubboTraceFilterTest {

    @AfterEach
    void tearDown() {
        TraceContext.clear();
    }

    // === Consumer 侧逻辑测试 ===

    @Test
    void consumer_shouldPutTraceIdIntoAttachments() {
        TraceContext.init("consumer-trace-123");

        Map<String, String> attachments = new HashMap<>();
        // 模拟 Consumer 行为：把 current traceId 写入 attachment
        String traceId = TraceContext.current();
        if (traceId != null) {
            attachments.put(TraceConstants.TRACE_ID_KEY, traceId);
        }

        assertEquals("consumer-trace-123", attachments.get(TraceConstants.TRACE_ID_KEY));
    }

    @Test
    void consumer_shouldSkipWhenNoTraceId() {
        assertNull(TraceContext.current());

        Map<String, String> attachments = new HashMap<>();
        String traceId = TraceContext.current();
        if (traceId != null) {
            attachments.put(TraceConstants.TRACE_ID_KEY, traceId);
        }

        assertNull(attachments.get(TraceConstants.TRACE_ID_KEY));
    }

    // === Provider 侧逻辑测试 ===

    @Test
    void provider_shouldInitWithExistingTraceId() {
        // 模拟 Provider 行为：从 attachment 取 traceId，调用 init
        String incomingTraceId = "incoming-dubbo-trace";
        TraceContext.init(incomingTraceId);

        assertEquals("incoming-dubbo-trace", TraceContext.current());
    }

    @Test
    void provider_shouldGenerateTraceIdWhenMissing() {
        assertNull(TraceContext.current());

        // 模拟 Provider 行为：attachment 中没有 traceId，生成新的
        TraceContext.init();

        assertNotNull(TraceContext.current());
        assertEquals(32, TraceContext.current().length());
    }

    @Test
    void provider_shouldClearAfterProcessing() {
        TraceContext.init("will-be-cleared");
        assertNotNull(TraceContext.current());

        // 模拟 Provider 行为：处理完后 clear
        TraceContext.clear();

        assertNull(TraceContext.current());
    }

    @Test
    void provider_shouldClearEvenOnError() {
        TraceContext.init("error-trace");
        assertNotNull(TraceContext.current());

        try {
            RuntimeException e = new RuntimeException("simulated error");
            throw e;
        } catch (RuntimeException ignored) {
            // 模拟 Filter 中 finally 的行为
        } finally {
            TraceContext.clear();
        }

        assertNull(TraceContext.current());
    }

    // === 端到端模拟 ===

    @Test
    void endToEnd_consumerToProvider() {
        // 1. Consumer 端：已有 traceId
        TraceContext.init("e2e-trace-id");
        String consumerTraceId = TraceContext.current();

        // 2. 序列化：traceId 通过 attachment 传递
        Map<String, String> attachments = new HashMap<>();
        attachments.put(TraceConstants.TRACE_ID_KEY, consumerTraceId);

        // Consumer 端 clear（Consumer 不需要 clear，但模拟请求结束）
        // Provider 端开始
        String receivedTraceId = attachments.get(TraceConstants.TRACE_ID_KEY);

        // 3. Provider 端：从 attachment 恢复 traceId
        TraceContext.clear(); // 模拟新线程环境
        assertNull(TraceContext.current());

        TraceContext.init(receivedTraceId);
        assertEquals("e2e-trace-id", TraceContext.current());

        // 4. Provider 处理完成后清理
        TraceContext.clear();
        assertNull(TraceContext.current());
    }
}
