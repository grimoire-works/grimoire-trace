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
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String traceId = httpRequest.getHeader(requestHeaderName);
        if (traceId == null || traceId.isEmpty()) {
            traceId = TraceContext.init();
        } else {
            TraceContext.init(traceId);
        }

        if (writeResponseHeader) {
            httpResponse.setHeader(responseHeaderName, traceId);
        }

        try {
            chain.doFilter(request, response);
        } finally {
            TraceContext.clear();
        }
    }

    @Override
    public void destroy() {
        // no-op
    }
}
