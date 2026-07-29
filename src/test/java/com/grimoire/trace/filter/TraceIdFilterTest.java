package com.grimoire.trace.filter;

import com.grimoire.trace.context.TraceContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TraceIdFilterTest {

    private final HttpServletRequest request = mock(HttpServletRequest.class);
    private final HttpServletResponse response = mock(HttpServletResponse.class);
    private final FilterChain chain = mock(FilterChain.class);

    @AfterEach
    void tearDown() {
        TraceContext.clear();
    }

    @Test
    void noHeader_generatesNewTraceId() throws Exception {
        when(request.getHeader("X-Trace-Id")).thenReturn(null);

        TraceIdFilter filter = new TraceIdFilter();
        filter.doFilter(request, response, chain);

        // 验证 response header 被设置了
        verify(response).setHeader(eq("X-Trace-Id"), notNull());
        // 验证 chain.doFilter 被调用
        verify(chain).doFilter(request, response);
    }

    @Test
    void existingHeader_usesProvidedTraceId() throws Exception {
        when(request.getHeader("X-Trace-Id")).thenReturn("incoming-trace-123");

        TraceIdFilter filter = new TraceIdFilter();
        filter.doFilter(request, response, chain);

        verify(response).setHeader("X-Trace-Id", "incoming-trace-123");
        verify(chain).doFilter(request, response);
    }

    @Test
    void customHeaderNames() throws Exception {
        when(request.getHeader("Custom-Req-Id")).thenReturn("custom-value");

        TraceIdFilter filter = new TraceIdFilter("Custom-Req-Id", "Custom-Resp-Id", true);
        filter.doFilter(request, response, chain);

        verify(response).setHeader("Custom-Resp-Id", "custom-value");
    }

    @Test
    void writeResponseHeaderDisabled() throws Exception {
        when(request.getHeader("X-Trace-Id")).thenReturn("some-id");

        TraceIdFilter filter = new TraceIdFilter("X-Trace-Id", "X-Trace-Id", false);
        filter.doFilter(request, response, chain);

        // 不应该写入 response header
        verify(response, never()).setHeader(anyString(), anyString());
    }

    @Test
    void traceContextAvailableDuringFilterChain() throws Exception {
        when(request.getHeader("X-Trace-Id")).thenReturn("chain-test-id");

        // 在 doFilter 回调中验证 TraceContext 有值
        doAnswer(invocation -> {
            assertEquals("chain-test-id", TraceContext.current());
            return null;
        }).when(chain).doFilter(request, response);

        TraceIdFilter filter = new TraceIdFilter();
        filter.doFilter(request, response, chain);
    }

    @Test
    void traceContextClearedAfterFilter() throws Exception {
        when(request.getHeader("X-Trace-Id")).thenReturn("will-be-cleared");

        TraceIdFilter filter = new TraceIdFilter();
        filter.doFilter(request, response, chain);

        // filter 执行后 context 应该被清理
        assertNull(TraceContext.current());
    }

    @Test
    void traceContextClearedEvenOnException() throws Exception {
        when(request.getHeader("X-Trace-Id")).thenReturn("exception-test");

        doThrow(new ServletException("test error")).when(chain).doFilter(request, response);

        TraceIdFilter filter = new TraceIdFilter();
        assertThrows(ServletException.class, () -> filter.doFilter(request, response, chain));

        // 即使异常，context 也应该被清理
        assertNull(TraceContext.current());
    }

    @Test
    void emptyHeader_generatesNewTraceId() throws Exception {
        when(request.getHeader("X-Trace-Id")).thenReturn("");

        TraceIdFilter filter = new TraceIdFilter();
        filter.doFilter(request, response, chain);

        // 空 header 等同于不存在，应该生成新的
        verify(response).setHeader(eq("X-Trace-Id"), notNull());
    }

    @Test
    void maliciousHeader_fallsBackToGeneratedTraceId() throws Exception {
        // 模拟日志注入攻击：header 含 \r\n
        when(request.getHeader("X-Trace-Id")).thenReturn("evil\r\nINFO faked");

        TraceIdFilter filter = new TraceIdFilter();
        filter.doFilter(request, response, chain);

        // 应该降级生成新的合法 traceId，而不是把恶意字符串写进 MDC / 响应 header
        verify(response).setHeader(eq("X-Trace-Id"), notNull());
        verify(response, never()).setHeader(eq("X-Trace-Id"), contains("\r\n"));
    }

    @Test
    void nonHttpRequest_passesThroughWithoutCast() throws Exception {
        // 非 HTTP 请求不应抛 ClassCastException
        ServletRequest nonHttpRequest = mock(ServletRequest.class);
        ServletResponse nonHttpResponse = mock(ServletResponse.class);

        TraceIdFilter filter = new TraceIdFilter();
        filter.doFilter(nonHttpRequest, nonHttpResponse, chain);

        verify(chain).doFilter(nonHttpRequest, nonHttpResponse);
        // 不应触碰 TraceContext
        assertNull(TraceContext.current());
    }
}
