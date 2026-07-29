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

  @Test
  void maliciousTraceId_fallsBackToGeneratedTraceId() throws Exception {
    // 模拟日志注入攻击：header 含 \r\n
    AtomicReference<String> writtenValue = new AtomicReference<>();

    ServletFilterHelper.processTrace(
        "evil\r\nINFO faked",
        "X-Trace-Id",
        true,
        (name, value) -> writtenValue.set(value),
        () -> {
          // 业务执行期间，TraceContext 不应被注入恶意字符串
          assertNotNull(TraceContext.current());
          assertFalse(TraceContext.current().contains("\r\n"));
        }
    );

    // 写入响应 header 的 traceId 必须是新生成的合法值，不含控制字符
    assertNotNull(writtenValue.get());
    assertFalse(writtenValue.get().contains("\r\n"));
    assertNull(TraceContext.current());
  }

  @Test
  void overlengthTraceId_fallsBackToGeneratedTraceId() throws Exception {
    StringBuilder evil = new StringBuilder();
    for (int i = 0; i < 129; i++) {
      evil.append("a");
    }
    AtomicReference<String> writtenValue = new AtomicReference<>();

    ServletFilterHelper.processTrace(
        evil.toString(),
        "X-Trace-Id",
        true,
        (name, value) -> writtenValue.set(value),
        () -> {}
    );

    // 超长 traceId 应被拒绝并降级为新生成（新生成的是 32 位 UUID）
    assertNotNull(writtenValue.get());
    assertTrue(writtenValue.get().length() <= 128);
  }
}
