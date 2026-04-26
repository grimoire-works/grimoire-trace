package com.grimoire.trace.aspect;

import com.grimoire.trace.context.TraceContext;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TraceIdAspectTest {

    @AfterEach
    void tearDown() {
        TraceContext.clear();
    }

    @Test
    void aroundScheduled_initAndClearTraceId() throws Throwable {
        TraceIdAspect aspect = new TraceIdAspect();
        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);
        when(pjp.proceed()).thenReturn("result");

        // 执行前应该没有 traceId
        assertNull(TraceContext.current());

        Object result = aspect.aroundScheduled(pjp);

        assertEquals("result", result);
        verify(pjp).proceed();
        // 执行后 traceId 应该被清理
        assertNull(TraceContext.current());
    }

    @Test
    void aroundScheduled_initTraceIdDuringExecution() throws Throwable {
        TraceIdAspect aspect = new TraceIdAspect();
        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);

        // 在 proceed 执行时验证 traceId 已设置
        when(pjp.proceed()).thenAnswer(invocation -> {
            assertNotNull(TraceContext.current());
            return null;
        });

        aspect.aroundScheduled(pjp);
    }

    @Test
    void aroundScheduled_clearsEvenOnException() throws Throwable {
        TraceIdAspect aspect = new TraceIdAspect();
        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);
        when(pjp.proceed()).thenThrow(new RuntimeException("test error"));

        assertThrows(RuntimeException.class, () -> aspect.aroundScheduled(pjp));
        // 即使异常，traceId 也应该被清理
        assertNull(TraceContext.current());
    }

    @Test
    void beforeConsumer_initWhenNoTraceId() {
        TraceIdAspect aspect = new TraceIdAspect();

        assertNull(TraceContext.current());
        aspect.beforeConsumer();

        assertNotNull(TraceContext.current());
    }

    @Test
    void beforeConsumer_skipWhenTraceIdExists() {
        TraceIdAspect aspect = new TraceIdAspect();

        TraceContext.init("existing-id");
        aspect.beforeConsumer();

        // 应该保留原有的 traceId
        assertEquals("existing-id", TraceContext.current());
    }
}
