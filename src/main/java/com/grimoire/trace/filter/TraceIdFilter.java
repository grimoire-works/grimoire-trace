package com.grimoire.trace.filter;

import com.grimoire.trace.context.TraceConstants;
import com.grimoire.trace.context.TraceContext;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * @Description Servlet Filter，自动从 HTTP 请求中提取或生成 traceId。
 * @Author 涵林
 * @Date 2026/4/25 17:30
 **/
public class TraceIdFilter implements Filter {

    private final String requestHeaderName;
    private final String responseHeaderName;
    private final boolean writeResponseHeader;

    /**
     * 使用默认配置创建 Filter。
     * <p>
     * 请求/响应 header 名均为 {@code X-Trace-Id}，自动写入响应 header。
     */
    public TraceIdFilter() {
        this(TraceConstants.DEFAULT_REQUEST_HEADER,
             TraceConstants.DEFAULT_RESPONSE_HEADER,
             true);
    }

    /**
     * 自定义配置创建 Filter。
     *
     * @param requestHeaderName   从哪个请求 header 读取 traceId
     * @param responseHeaderName  写入哪个响应 header
     * @param writeResponseHeader 是否将 traceId 写入响应 header
     */
    public TraceIdFilter(String requestHeaderName, String responseHeaderName, boolean writeResponseHeader) {
        this.requestHeaderName = requestHeaderName;
        this.responseHeaderName = responseHeaderName;
        this.writeResponseHeader = writeResponseHeader;
    }

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        // no-op
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        // 非 HTTP 请求（如 WebSocket 升级前）直接放行，不强转以避免 ClassCastException
        if (!(request instanceof HttpServletRequest) || !(response instanceof HttpServletResponse)) {
            chain.doFilter(request, response);
            return;
        }

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String traceId = resolveTraceId(httpRequest);

        if (writeResponseHeader) {
            httpResponse.setHeader(responseHeaderName, traceId);
        }

        try {
            chain.doFilter(request, response);
        } finally {
            TraceContext.clear();
        }
    }

    /**
     * 从请求 header 提取 traceId；不存在或非法时生成新的 traceId。
     *
     * @param httpRequest HTTP 请求
     * @return 最终使用的 traceId
     */
    private String resolveTraceId(HttpServletRequest httpRequest) {
        String incoming = httpRequest.getHeader(requestHeaderName);
        if (incoming == null || incoming.isEmpty()) {
            return TraceContext.init();
        }
        try {
            TraceContext.init(incoming);
            return incoming;
        } catch (IllegalArgumentException e) {
            // 非法 traceId（含控制字符等）降级为新生成，避免攻击者污染日志
            return TraceContext.init();
        }
    }

    @Override
    public void destroy() {
        // no-op
    }
}
