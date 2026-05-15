package com.grimoire.trace.filter;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.web.filter.OncePerRequestFilter;

import com.grimoire.trace.context.TraceConstants;

/**
 * @Description Servlet Filter，自动从 HTTP 请求中提取或生成 traceId。
 * 继承 Spring {@link OncePerRequestFilter}，确保每个请求只过滤一次。
 * 基于 Jakarta Servlet 6.0（Spring Boot 3.x）。
 * @Author 涵林
 * @Date 2026/4/25 17:30
 **/
public class TraceIdFilter extends OncePerRequestFilter {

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
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    String traceId = request.getHeader(requestHeaderName);

    try {
      ServletFilterHelper.processTrace(
          traceId,
          responseHeaderName,
          writeResponseHeader,
          response::setHeader,
          wrapChainAction(filterChain, request, response)
      );
    } catch (FilterExceptionWrapper wrapper) {
      Throwable cause = wrapper.getCause();
      if (cause instanceof ServletException) {
        throw (ServletException) cause;
      }
      if (cause instanceof IOException) {
        throw (IOException) cause;
      }
      if (cause instanceof RuntimeException) {
        throw (RuntimeException) cause;
      }
      throw new RuntimeException(cause);
    } catch (ServletException | IOException | RuntimeException e) {
      throw e;
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * 将 FilterChain.doFilter 调用包装为 Runnable，通过 unchecked 异常透传 checked 异常。
   */
  private static Runnable wrapChainAction(FilterChain filterChain, HttpServletRequest request, HttpServletResponse response) {
    return () -> {
      try {
        filterChain.doFilter(request, response);
      } catch (ServletException | IOException | RuntimeException e) {
        throw new FilterExceptionWrapper(e);
      } catch (Exception e) {
        throw new FilterExceptionWrapper(e);
      }
    };
  }

  /**
   * 用于在 Runnable 中透传 checked 异常的包装器。
   */
  private static class FilterExceptionWrapper extends RuntimeException {

    FilterExceptionWrapper(Throwable cause) {
      super(cause);
    }
  }
}
