package com.grimoire.trace.filter;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.grimoire.trace.context.TraceContext;

import static org.junit.jupiter.api.Assertions.*;

/**
 * @Description ServletFilterHelper 单元测试。
 * @Author 涵林
 * @Date 2026/5/14 23:00
 **/
class ServletFilterHelperTest {

  @AfterEach
  void tearDown() {
    TraceContext.clear();
  }

  @Test
  void noTraceId_generatesNewTraceId() throws Exception {
    AtomicReference<String> writtenHeader = new AtomicReference<>();
    AtomicReference<String> writtenValue = new AtomicReference<>();

    ServletFilterHelper.processTrace(
        null,
        "X-Trace-Id",
        true,
        (name, value) -> {
          writtenHeader.set(name);
          writtenValue.set(value);
        },
        () -> {
          assertNotNull(TraceContext.current());
        }
    );

    assertEquals("X-Trace-Id", writtenHeader.get());
    assertNotNull(writtenValue.get());
    assertFalse(writtenValue.get().isEmpty());
    assertNull(TraceContext.current());
  }

  @Test
  void existingTraceId_usesProvidedTraceId() throws Exception {
    AtomicReference<String> writtenValue = new AtomicReference<>();

    ServletFilterHelper.processTrace(
        "incoming-trace-123",
        "X-Trace-Id",
        true,
        (name, value) -> writtenValue.set(value),
        () -> assertEquals("incoming-trace-123", TraceContext.current())
    );

    assertEquals("incoming-trace-123", writtenValue.get());
    assertNull(TraceContext.current());
  }

  @Test
  void customHeaderNames_writtenCorrectly() throws Exception {
    AtomicReference<String> writtenHeader = new AtomicReference<>();
    AtomicReference<String> writtenValue = new AtomicReference<>();

    ServletFilterHelper.processTrace(
        "custom-value",
        "Custom-Resp-Id",
        true,
        (name, value) -> {
          writtenHeader.set(name);
          writtenValue.set(value);
        },
        () -> {}
    );

    assertEquals("Custom-Resp-Id", writtenHeader.get());
    assertEquals("custom-value", writtenValue.get());
  }

  @Test
  void writeResponseHeaderDisabled_doesNotInvokeWriter() throws Exception {
    boolean[] writerCalled = {false};

    ServletFilterHelper.processTrace(
        "some-id",
        "X-Trace-Id",
        false,
        (name, value) -> writerCalled[0] = true,
        () -> {}
    );

    assertFalse(writerCalled[0]);
    assertNull(TraceContext.current());
  }

  @Test
  void exceptionInChainAction_clearsTraceContext() {
    RuntimeException testException = new RuntimeException("test error");

    RuntimeException thrown = assertThrows(RuntimeException.class, () ->
        ServletFilterHelper.processTrace(
            "exception-test",
            "X-Trace-Id",
            true,
            (name, value) -> {},
            () -> {
              throw testException;
            }
        )
    );

    assertEquals(testException, thrown);
    assertNull(TraceContext.current());
  }
}
