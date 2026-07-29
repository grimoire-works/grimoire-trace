package com.grimoire.trace.context;

import com.alibaba.ttl.TtlCallable;
import com.grimoire.trace.generator.TraceIdGenerator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class TraceContextTest {

    @AfterEach
    void tearDown() {
        TraceContext.clear();
        // 恢复默认生成器
        TraceContext.setGenerator(() -> java.util.UUID.randomUUID().toString().toLowerCase().replace("-", ""));
    }

    @Test
    void init_generatesAndSetsTraceId() {
        String traceId = TraceContext.init();

        assertNotNull(traceId);
        assertEquals(32, traceId.length());
        assertEquals(traceId, TraceContext.current());
    }

    @Test
    void init_withProvidedId_setsExactId() {
        String traceId = TraceContext.init("my-custom-id");

        assertEquals("my-custom-id", traceId);
        assertEquals("my-custom-id", TraceContext.current());
    }

    @Test
    void init_withNull_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> TraceContext.init((String) null));
    }

    @Test
    void init_withEmpty_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> TraceContext.init(""));
    }

    @Test
    void init_withCrlfInjection_throwsException() {
        // 防御日志注入：\r\n 不能进入 MDC
        assertThrows(IllegalArgumentException.class, () -> TraceContext.init("evil\r\nINFO faked"));
    }

    @Test
    void init_withSpace_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> TraceContext.init("trace id"));
    }

    @Test
    void init_withOverlength_throwsException() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 129; i++) {
            sb.append("a");
        }
        assertThrows(IllegalArgumentException.class, () -> TraceContext.init(sb.toString()));
    }

    @Test
    void init_withValidCharacters_succeeds() {
        // 允许字母、数字、下划线、短横线、冒号、点
        assertEquals("aB123_-.:", TraceContext.init("aB123_-.:"));
    }

    @Test
    void current_returnsNullBeforeInit() {
        assertNull(TraceContext.current());
    }

    @Test
    void hasTraceId_returnsFalseBeforeInit() {
        assertFalse(TraceContext.hasTraceId());
    }

    @Test
    void hasTraceId_returnsTrueAfterInit() {
        TraceContext.init();
        assertTrue(TraceContext.hasTraceId());
    }

    @Test
    void clear_removesTraceId() {
        TraceContext.init();
        assertNotNull(TraceContext.current());

        TraceContext.clear();
        assertNull(TraceContext.current());
        assertFalse(TraceContext.hasTraceId());
    }

    @Test
    void mdc_synchronizedWithTraceId() {
        assertNull(MDC.get(TraceConstants.TRACE_ID_KEY));

        String traceId = TraceContext.init();
        assertEquals(traceId, MDC.get(TraceConstants.TRACE_ID_KEY));

        TraceContext.clear();
        assertNull(MDC.get(TraceConstants.TRACE_ID_KEY));
    }

    @Test
    void setGenerator_usesCustomGenerator() {
        TraceContext.setGenerator(() -> "fixed-id-12345");

        String traceId = TraceContext.init();
        assertEquals("fixed-id-12345", traceId);
    }

    @Test
    void setGenerator_withNull_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> TraceContext.setGenerator(null));
    }

    @Test
    void crossThreadPropagation_withTtl() throws Exception {
        String traceId = TraceContext.init();

        ExecutorService executor = Executors.newFixedThreadPool(1);
        // 用 TTL 装饰的 Callable 来传播上下文
        Future<String> future = executor.submit(
                TtlCallable.get(() -> TraceContext.current())
        );

        assertEquals(traceId, future.get());
        executor.shutdown();
    }

    @Test
    void crossThreadPropagation_ttlCapturesLatestValue() throws Exception {
        // TTL 在 submit 时捕获当前值，而非线程创建时继承
        String firstId = TraceContext.init("id-first");

        ExecutorService executor = Executors.newFixedThreadPool(1);
        // 第一次提交，TTL 捕获 "id-first"
        Future<String> f1 = executor.submit(TtlCallable.get(TraceContext::current));
        assertEquals("id-first", f1.get());

        // 修改 traceId
        TraceContext.init("id-second");
        // 第二次提交，TTL 捕获 "id-second"
        Future<String> f2 = executor.submit(TtlCallable.get(TraceContext::current));
        assertEquals("id-second", f2.get());

        executor.shutdown();
    }
}
