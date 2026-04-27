package com.grimoire.trace.aspect;

import com.grimoire.trace.context.TraceContext;
import com.grimoire.trace.event.TraceAwareEvent;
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

    // ---- @Scheduled ----

    @Test
    void aroundScheduled_initAndClearTraceId() throws Throwable {
        TraceIdAspect aspect = new TraceIdAspect();
        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);
        when(pjp.proceed()).thenReturn("result");

        assertNull(TraceContext.current());

        Object result = aspect.aroundScheduled(pjp);

        assertEquals("result", result);
        verify(pjp).proceed();
        assertNull(TraceContext.current());
    }

    @Test
    void aroundScheduled_initTraceIdDuringExecution() throws Throwable {
        TraceIdAspect aspect = new TraceIdAspect();
        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);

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
        assertNull(TraceContext.current());
    }

    // ---- Consumer ----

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

        assertEquals("existing-id", TraceContext.current());
    }

    // ---- @EventListener with TraceAwareEvent ----

    @Test
    void aroundEventListener_initTraceIdFromEvent() throws Throwable {
        TraceIdAspect aspect = new TraceIdAspect();
        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);
        TraceAwareEvent event = mock(TraceAwareEvent.class);
        when(event.getTraceId()).thenReturn("event-trace-id");
        when(pjp.getArgs()).thenReturn(new Object[]{event});
        when(pjp.proceed()).thenReturn(null);

        assertNull(TraceContext.current());
        aspect.aroundEventListener(pjp);

        assertNull(TraceContext.current());
        verify(pjp).proceed();
    }

    @Test
    void aroundEventListener_traceIdAvailableDuringExecution() throws Throwable {
        TraceIdAspect aspect = new TraceIdAspect();
        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);
        TraceAwareEvent event = mock(TraceAwareEvent.class);
        when(event.getTraceId()).thenReturn("event-trace-id");
        when(pjp.getArgs()).thenReturn(new Object[]{event});

        when(pjp.proceed()).thenAnswer(invocation -> {
            assertEquals("event-trace-id", TraceContext.current());
            return null;
        });

        aspect.aroundEventListener(pjp);
    }

    @Test
    void aroundEventListener_clearsAfterExecution() throws Throwable {
        TraceIdAspect aspect = new TraceIdAspect();
        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);
        TraceAwareEvent event = mock(TraceAwareEvent.class);
        when(event.getTraceId()).thenReturn("event-trace-id");
        when(pjp.getArgs()).thenReturn(new Object[]{event});
        when(pjp.proceed()).thenReturn(null);

        aspect.aroundEventListener(pjp);

        assertNull(TraceContext.current());
    }

    @Test
    void aroundEventListener_clearsEvenOnException() throws Throwable {
        TraceIdAspect aspect = new TraceIdAspect();
        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);
        TraceAwareEvent event = mock(TraceAwareEvent.class);
        when(event.getTraceId()).thenReturn("event-trace-id");
        when(pjp.getArgs()).thenReturn(new Object[]{event});
        when(pjp.proceed()).thenThrow(new RuntimeException("listener error"));

        assertThrows(RuntimeException.class, () -> aspect.aroundEventListener(pjp));
        assertNull(TraceContext.current());
    }

    @Test
    void aroundEventListener_skipWhenNotTraceAwareEvent() throws Throwable {
        TraceIdAspect aspect = new TraceIdAspect();
        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);
        when(pjp.getArgs()).thenReturn(new Object[]{"plain-string-event"});
        when(pjp.proceed()).thenReturn(null);

        aspect.aroundEventListener(pjp);

        assertNull(TraceContext.current());
        verify(pjp).proceed();
    }

    @Test
    void aroundEventListener_skipWhenTraceIdIsNull() throws Throwable {
        TraceIdAspect aspect = new TraceIdAspect();
        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);
        TraceAwareEvent event = mock(TraceAwareEvent.class);
        when(event.getTraceId()).thenReturn(null);
        when(pjp.getArgs()).thenReturn(new Object[]{event});
        when(pjp.proceed()).thenReturn(null);

        aspect.aroundEventListener(pjp);

        assertNull(TraceContext.current());
        verify(pjp).proceed();
    }

    @Test
    void aroundEventListener_skipWhenArgsIsNull() throws Throwable {
        TraceIdAspect aspect = new TraceIdAspect();
        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);
        when(pjp.getArgs()).thenReturn(null);
        when(pjp.proceed()).thenReturn(null);

        aspect.aroundEventListener(pjp);

        assertNull(TraceContext.current());
        verify(pjp).proceed();
    }
}
