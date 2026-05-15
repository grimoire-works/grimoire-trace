package com.grimoire.trace.autoconfigure;

import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

import com.grimoire.trace.aspect.TraceIdAspect;
import com.grimoire.trace.filter.TraceIdFilter;

/**
 * @Description 链路追踪自动配置类（Spring Boot 3.x / Jakarta Servlet 版本）。
 * 根据 classpath 和配置属性条件注册 Filter、Aspect 等 Bean。
 * @Author 涵林
 * @Date 2026/5/14 23:00
 **/
@Configuration
@EnableConfigurationProperties(TraceProperties.class)
public class TraceAutoConfiguration {

  /**
   * 注册 Jakarta Servlet 版本的 TraceIdFilter。
   */
  @Bean
  @ConditionalOnClass(name = "jakarta.servlet.Filter")
  @ConditionalOnProperty(prefix = "grimoire.trace", name = "enable-filter", havingValue = "true", matchIfMissing = true)
  public FilterRegistrationBean<TraceIdFilter> traceIdFilterRegistration(TraceProperties properties) {
    TraceIdFilter filter = new TraceIdFilter(
        properties.getRequestHeaderName(),
        properties.getResponseHeaderName(),
        properties.isWriteResponseHeader()
    );
    FilterRegistrationBean<TraceIdFilter> registration = new FilterRegistrationBean<>(filter);
    registration.addUrlPatterns("/*");
    registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
    registration.setName("traceIdFilter");
    return registration;
  }

  /**
   * 注册 TraceIdAspect 切面。
   */
  @Bean
  @ConditionalOnClass(name = "org.aspectj.lang.annotation.Aspect")
  @ConditionalOnProperty(prefix = "grimoire.trace", name = "enable-aspect", havingValue = "true", matchIfMissing = true)
  public TraceIdAspect traceIdAspect() {
    return new TraceIdAspect();
  }
}
