package com.grimoire.trace.autoconfigure;

import org.springframework.boot.context.properties.ConfigurationProperties;

import com.grimoire.trace.context.TraceConstants;

/**
 * @Description 链路追踪配置属性类。
 * 绑定 {@code grimoire.trace} 前缀的配置项，用于外部化链路追踪相关参数。
 * <p>
 * 纯 POJO，不依赖任何 javax/jakarta Servlet API。
 * @Author 涵林
 * @Date 2026/5/14 23:00
 **/
@ConfigurationProperties(prefix = "grimoire.trace")
public class TraceProperties {

    /**
     * 从哪个 HTTP 请求 header 中读取 traceId。
     */
    private String requestHeaderName = TraceConstants.DEFAULT_REQUEST_HEADER;

    /**
     * 将 traceId 写入哪个 HTTP 响应 header。
     */
    private String responseHeaderName = TraceConstants.DEFAULT_RESPONSE_HEADER;

    /**
     * 是否将 traceId 写入响应 header。
     */
    private boolean writeResponseHeader = true;

    /**
     * 是否启用 Servlet Filter 自动注册。
     */
    private boolean enableFilter = true;

    /**
     * 是否启用 AOP 切面自动注册。
     */
    private boolean enableAspect = true;

    public String getRequestHeaderName() {
        return requestHeaderName;
    }

    public void setRequestHeaderName(String requestHeaderName) {
        this.requestHeaderName = requestHeaderName;
    }

    public String getResponseHeaderName() {
        return responseHeaderName;
    }

    public void setResponseHeaderName(String responseHeaderName) {
        this.responseHeaderName = responseHeaderName;
    }

    public boolean isWriteResponseHeader() {
        return writeResponseHeader;
    }

    public void setWriteResponseHeader(boolean writeResponseHeader) {
        this.writeResponseHeader = writeResponseHeader;
    }

    public boolean isEnableFilter() {
        return enableFilter;
    }

    public void setEnableFilter(boolean enableFilter) {
        this.enableFilter = enableFilter;
    }

    public boolean isEnableAspect() {
        return enableAspect;
    }

    public void setEnableAspect(boolean enableAspect) {
        this.enableAspect = enableAspect;
    }
}
