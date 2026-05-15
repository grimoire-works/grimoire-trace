package com.grimoire.trace.autoconfigure;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URL;
import java.util.Enumeration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.core.Ordered;

import com.grimoire.trace.aspect.TraceIdAspect;
import com.grimoire.trace.filter.TraceIdFilter;

import static org.junit.jupiter.api.Assertions.*;

/**
 * @Description TraceAutoConfiguration 单元测试（Spring Boot 3.x / Jakarta 版本）。
 * 覆盖条件化 Bean 注册、属性控制、配置外化、spring.factories 等场景。
 *
 * @Author 涵林
 * @Date 2026/5/14 23:00
 **/
class TraceAutoConfigurationTest {

  private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
      .withConfiguration(AutoConfigurations.of(TraceAutoConfiguration.class));

  // ---- @EnableConfigurationProperties 绑定验证 ----

  @Nested
  @DisplayName("@EnableConfigurationProperties 绑定验证")
  class EnableConfigurationPropertiesTest {

    @Test
    @DisplayName("TraceProperties Bean 被自动注册")
    void tracePropertiesBeanIsRegistered() {
      contextRunner.run(context -> {
        TraceProperties properties = context.getBean(TraceProperties.class);
        assertNotNull(properties,
            "TraceProperties Bean 应被 @EnableConfigurationProperties 自动注册"
        );
      });
    }

    @Test
    @DisplayName("TraceAutoConfiguration 使用 @Configuration 注解")
    void classHasConfigurationAnnotation() {
      assertNotNull(
          TraceAutoConfiguration.class.getAnnotation(
              org.springframework.context.annotation.Configuration.class),
          "TraceAutoConfiguration 应带有 @Configuration 注解"
      );
    }
  }

  // ---- Filter 条件注册验证 ----

  @Nested
  @DisplayName("Filter 条件注册验证")
  class FilterConditionalRegistrationTest {

    @Test
    @DisplayName("默认配置下 traceIdFilterRegistration Bean 存在")
    void filterRegisteredByDefault() {
      contextRunner.run(context -> {
        assertTrue(context.containsBean("traceIdFilterRegistration"),
            "classpath 存在 jakarta.servlet.Filter 时应注册 traceIdFilterRegistration"
        );

        FilterRegistrationBean<?> registration = context.getBean(
            "traceIdFilterRegistration", FilterRegistrationBean.class);
        assertEquals(Ordered.HIGHEST_PRECEDENCE, registration.getOrder(),
            "FilterRegistrationBean 的 order 应为 HIGHEST_PRECEDENCE"
        );

        Object filter = registration.getFilter();
        assertTrue(filter instanceof TraceIdFilter,
            "FilterRegistrationBean 中的 Filter 应为 TraceIdFilter 类型"
        );
      });
    }

    @Test
    @DisplayName("FilterRegistrationBean 包含 TraceIdFilter 实例")
    void filterRegistrationContainsCorrectFilterType() {
      contextRunner.run(context -> {
        FilterRegistrationBean<?> registration = context.getBean(
            "traceIdFilterRegistration", FilterRegistrationBean.class);
        Object filter = registration.getFilter();
        assertTrue(filter instanceof TraceIdFilter,
            "FilterRegistrationBean 中的 Filter 应为 TraceIdFilter 类型"
        );
      });
    }
  }

  // ---- Aspect 条件注册验证 ----

  @Nested
  @DisplayName("Aspect 条件注册验证")
  class AspectConditionalRegistrationTest {

    @Test
    @DisplayName("默认配置下 TraceIdAspect Bean 被注册")
    void aspectRegisteredByDefault() {
      contextRunner.run(context -> {
        assertTrue(context.containsBean("traceIdAspect"),
            "classpath 存在 AspectJ 时应注册 traceIdAspect Bean"
        );
        assertTrue(context.getBean("traceIdAspect") instanceof TraceIdAspect,
            "traceIdAspect Bean 应为 TraceIdAspect 类型"
        );
      });
    }
  }

  // ---- enable-filter=false 时不注册 Filter Bean ----

  @Nested
  @DisplayName("enable-filter=false 时不注册 Filter Bean")
  class DisableFilterTest {

    @Test
    @DisplayName("grimoire.trace.enable-filter=false 时不注册 FilterRegistrationBean")
    void filterNotRegisteredWhenDisabled() {
      contextRunner
          .withPropertyValues("grimoire.trace.enable-filter=false")
          .run(context -> {
            assertFalse(context.containsBean("traceIdFilterRegistration"),
                "enable-filter=false 时不应注册 traceIdFilterRegistration"
            );
          });
    }

    @Test
    @DisplayName("enable-filter=false 时无任何 FilterRegistrationBean")
    void noFilterRegistrationBeanWhenDisabled() {
      contextRunner
          .withPropertyValues("grimoire.trace.enable-filter=false")
          .run(context -> {
            String[] beanNames = context.getBeanNamesForType(FilterRegistrationBean.class);
            assertEquals(0, beanNames.length,
                "enable-filter=false 时不应有任何 FilterRegistrationBean"
            );
          });
    }

    @Test
    @DisplayName("enable-filter=false 时 TraceIdAspect Bean 仍注册")
    void aspectStillRegisteredWhenFilterDisabled() {
      contextRunner
          .withPropertyValues("grimoire.trace.enable-filter=false")
          .run(context -> {
            assertTrue(context.containsBean("traceIdAspect"),
                "enable-filter=false 不影响 traceIdAspect 注册"
            );
          });
    }
  }

  // ---- enable-aspect=false 时不注册 TraceIdAspect Bean ----

  @Nested
  @DisplayName("enable-aspect=false 时不注册 TraceIdAspect Bean")
  class DisableAspectTest {

    @Test
    @DisplayName("grimoire.trace.enable-aspect=false 时不注册 TraceIdAspect")
    void aspectNotRegisteredWhenDisabled() {
      contextRunner
          .withPropertyValues("grimoire.trace.enable-aspect=false")
          .run(context -> {
            assertFalse(context.containsBean("traceIdAspect"),
                "enable-aspect=false 时不应注册 traceIdAspect"
            );
          });
    }

    @Test
    @DisplayName("enable-aspect=false 时 Filter Bean 仍注册")
    void filterStillRegisteredWhenAspectDisabled() {
      contextRunner
          .withPropertyValues("grimoire.trace.enable-aspect=false")
          .run(context -> {
            assertTrue(context.containsBean("traceIdFilterRegistration"),
                "enable-aspect=false 不影响 Filter 注册"
            );
          });
    }
  }

  // ---- spring.factories 注册验证 ----

  @Nested
  @DisplayName("spring.factories 注册验证")
  class SpringFactoriesTest {

    @Test
    @DisplayName("spring.factories 文件存在于 classpath")
    void springFactoriesFileExists() throws Exception {
      Enumeration<URL> resources = TraceAutoConfigurationTest.class.getClassLoader()
          .getResources("META-INF/spring.factories");
      assertTrue(resources.hasMoreElements(),
          "classpath 上应存在 META-INF/spring.factories 文件"
      );
    }

    @Test
    @DisplayName("spring.factories 中注册了 EnableAutoConfiguration -> TraceAutoConfiguration")
    void traceAutoConfigurationRegisteredInSpringFactories() throws Exception {
      String content = readProjectSpringFactories();
      assertNotNull(content, "META-INF/spring.factories 内容不应为 null");

      assertTrue(content.contains("org.springframework.boot.autoconfigure.EnableAutoConfiguration"),
          "spring.factories 应包含 EnableAutoConfiguration key"
      );
      assertTrue(content.contains("com.grimoire.trace.autoconfigure.TraceAutoConfiguration"),
          "spring.factories 应包含 TraceAutoConfiguration 全限定类名"
      );
    }

    private String readProjectSpringFactories() throws Exception {
      Enumeration<URL> resources = TraceAutoConfigurationTest.class.getClassLoader()
          .getResources("META-INF/spring.factories");
      while (resources.hasMoreElements()) {
        URL url = resources.nextElement();
        String path = url.getPath();
        if (path.contains("test-classes") || path.contains("/classes/")) {
          String content = readUrlContent(url);
          if (content.contains("TraceAutoConfiguration")) {
            return content;
          }
        }
      }
      resources = TraceAutoConfigurationTest.class.getClassLoader()
          .getResources("META-INF/spring.factories");
      StringBuilder all = new StringBuilder();
      while (resources.hasMoreElements()) {
        all.append(readUrlContent(resources.nextElement()));
      }
      return all.toString();
    }

    private String readUrlContent(URL url) throws Exception {
      StringBuilder sb = new StringBuilder();
      try (BufferedReader reader = new BufferedReader(new InputStreamReader(url.openStream()))) {
        String line;
        while ((line = reader.readLine()) != null) {
          sb.append(line).append("\n");
        }
      }
      return sb.toString();
    }
  }

  // ---- FilterRegistrationBean 配置细节验证 ----

  @Nested
  @DisplayName("FilterRegistrationBean 配置细节验证")
  class FilterRegistrationBeanDetailTest {

    @Test
    @DisplayName("FilterRegistrationBean urlPatterns 为 /*")
    void filterUrlPatterns() {
      contextRunner.run(context -> {
        FilterRegistrationBean<?> registration = context.getBean(
            "traceIdFilterRegistration", FilterRegistrationBean.class);
        assertTrue(registration.getUrlPatterns().contains("/*"),
            "FilterRegistrationBean 的 urlPatterns 应包含 /*"
        );
      });
    }

    @Test
    @DisplayName("FilterRegistrationBean name 设置为 traceIdFilter")
    void filterName() {
      contextRunner.run(context -> {
        FilterRegistrationBean<?> registration = context.getBean(
            "traceIdFilterRegistration", FilterRegistrationBean.class);
        String name = getRegistrationName(registration);
        assertEquals("traceIdFilter", name,
            "FilterRegistrationBean 的 name 应为 traceIdFilter"
        );
      });
    }
  }

  // ---- 配置外化生效验证 ----

  @Nested
  @DisplayName("配置外化生效验证")
  class ConfigurationExternalizationTest {

    @Test
    @DisplayName("自定义 requestHeaderName 通过 TraceProperties 传递到 TraceIdFilter")
    void customRequestHeaderNamePassedToFilter() {
      contextRunner
          .withPropertyValues("grimoire.trace.request-header-name=X-Custom-Req-Id")
          .run(context -> {
            TraceProperties properties = context.getBean(TraceProperties.class);
            assertEquals("X-Custom-Req-Id", properties.getRequestHeaderName(),
                "自定义 requestHeaderName 应通过 TraceProperties 传递"
            );

            FilterRegistrationBean<?> registration = context.getBean(
                "traceIdFilterRegistration", FilterRegistrationBean.class);
            TraceIdFilter filter = (TraceIdFilter) registration.getFilter();

            String headerName = getStringField(filter, "requestHeaderName");
            assertEquals("X-Custom-Req-Id", headerName,
                "自定义 requestHeaderName 应传递到 TraceIdFilter 构造函数"
            );
          });
    }

    @Test
    @DisplayName("自定义 responseHeaderName 通过 TraceProperties 传递到 TraceIdFilter")
    void customResponseHeaderNamePassedToFilter() {
      contextRunner
          .withPropertyValues("grimoire.trace.response-header-name=X-Custom-Resp-Id")
          .run(context -> {
            TraceProperties properties = context.getBean(TraceProperties.class);
            assertEquals("X-Custom-Resp-Id", properties.getResponseHeaderName(),
                "自定义 responseHeaderName 应通过 TraceProperties 传递"
            );

            FilterRegistrationBean<?> registration = context.getBean(
                "traceIdFilterRegistration", FilterRegistrationBean.class);
            TraceIdFilter filter = (TraceIdFilter) registration.getFilter();

            String headerName = getStringField(filter, "responseHeaderName");
            assertEquals("X-Custom-Resp-Id", headerName,
                "自定义 responseHeaderName 应传递到 TraceIdFilter 构造函数"
            );
          });
    }

    @Test
    @DisplayName("writeResponseHeader=false 通过 TraceProperties 传递到 TraceIdFilter")
    void writeResponseHeaderFalsePassedToFilter() {
      contextRunner
          .withPropertyValues("grimoire.trace.write-response-header=false")
          .run(context -> {
            TraceProperties properties = context.getBean(TraceProperties.class);
            assertFalse(properties.isWriteResponseHeader(),
                "writeResponseHeader=false 应通过 TraceProperties 传递"
            );

            FilterRegistrationBean<?> registration = context.getBean(
                "traceIdFilterRegistration", FilterRegistrationBean.class);
            TraceIdFilter filter = (TraceIdFilter) registration.getFilter();

            boolean writeHeader = getBooleanField(filter, "writeResponseHeader");
            assertFalse(writeHeader,
                "writeResponseHeader=false 应传递到 TraceIdFilter 构造函数"
            );
          });
    }

    @Test
    @DisplayName("全部自定义属性同时传递到 TraceIdFilter")
    void allCustomPropertiesPassedToFilter() {
      contextRunner
          .withPropertyValues(
              "grimoire.trace.request-header-name=X-Req",
              "grimoire.trace.response-header-name=X-Resp",
              "grimoire.trace.write-response-header=false"
          )
          .run(context -> {
            FilterRegistrationBean<?> registration = context.getBean(
                "traceIdFilterRegistration", FilterRegistrationBean.class);
            TraceIdFilter filter = (TraceIdFilter) registration.getFilter();

            assertEquals("X-Req", getStringField(filter, "requestHeaderName"),
                "自定义 requestHeaderName 应传递"
            );
            assertEquals("X-Resp", getStringField(filter, "responseHeaderName"),
                "自定义 responseHeaderName 应传递"
            );
            assertFalse(getBooleanField(filter, "writeResponseHeader"),
                "自定义 writeResponseHeader 应传递"
            );
          });
    }

    @Test
    @DisplayName("默认配置下 Filter 使用默认 header 名")
    void defaultHeaderNamesUsedInFilter() {
      contextRunner.run(context -> {
        FilterRegistrationBean<?> registration = context.getBean(
            "traceIdFilterRegistration", FilterRegistrationBean.class);
        TraceIdFilter filter = (TraceIdFilter) registration.getFilter();

        assertEquals("X-Trace-Id", getStringField(filter, "requestHeaderName"),
            "默认 requestHeaderName 应为 X-Trace-Id"
        );
        assertEquals("X-Trace-Id", getStringField(filter, "responseHeaderName"),
            "默认 responseHeaderName 应为 X-Trace-Id"
        );
        assertTrue(getBooleanField(filter, "writeResponseHeader"),
            "默认 writeResponseHeader 应为 true"
        );
      });
    }
  }

  // ---- 组合条件测试 ----

  @Nested
  @DisplayName("组合条件测试")
  class CombinedConditionsTest {

    @Test
    @DisplayName("默认配置下注册 Filter + TraceIdAspect + TraceProperties")
    void allBeansRegisteredByDefault() {
      contextRunner.run(context -> {
        assertTrue(context.containsBean("traceIdFilterRegistration"),
            "默认配置下应注册 traceIdFilterRegistration"
        );
        assertTrue(context.containsBean("traceIdAspect"),
            "默认配置下应注册 traceIdAspect"
        );
        assertNotNull(context.getBean(TraceProperties.class),
            "默认配置下应注册 TraceProperties"
        );
      });
    }

    @Test
    @DisplayName("全部禁用后仅 TraceProperties 存在")
    void onlyTracePropertiesWhenAllDisabled() {
      contextRunner
          .withPropertyValues(
              "grimoire.trace.enable-filter=false",
              "grimoire.trace.enable-aspect=false"
          )
          .run(context -> {
            assertFalse(context.containsBean("traceIdFilterRegistration"),
                "全部禁用后不应注册 traceIdFilterRegistration"
            );
            assertFalse(context.containsBean("traceIdAspect"),
                "全部禁用后不应注册 traceIdAspect"
            );
            assertNotNull(context.getBean(TraceProperties.class),
                "即使全部禁用，TraceProperties 仍应注册"
            );
          });
    }

    @Test
    @DisplayName("enable-filter=true 显式设置时 Filter 正常注册")
    void filterRegisteredWhenExplicitlyEnabled() {
      contextRunner
          .withPropertyValues("grimoire.trace.enable-filter=true")
          .run(context -> {
            assertTrue(context.containsBean("traceIdFilterRegistration"),
                "enable-filter=true 时应注册 traceIdFilterRegistration"
            );
          });
    }

    @Test
    @DisplayName("enable-aspect=true 显式设置时 TraceIdAspect 正常注册")
    void aspectRegisteredWhenExplicitlyEnabled() {
      contextRunner
          .withPropertyValues("grimoire.trace.enable-aspect=true")
          .run(context -> {
            assertTrue(context.containsBean("traceIdAspect"),
                "enable-aspect=true 时应注册 traceIdAspect"
            );
          });
    }
  }

  // ---- 辅助方法 ----

  private static String getRegistrationName(FilterRegistrationBean<?> registration) {
    try {
      java.lang.reflect.Field field = registration.getClass().getSuperclass().getSuperclass()
          .getDeclaredField("name");
      field.setAccessible(true);
      return (String) field.get(registration);
    } catch (NoSuchFieldException | IllegalAccessException e) {
      throw new RuntimeException("Failed to access field: name", e);
    }
  }

  private static String getStringField(TraceIdFilter filter, String fieldName) {
    try {
      java.lang.reflect.Field field = TraceIdFilter.class.getDeclaredField(fieldName);
      field.setAccessible(true);
      return (String) field.get(filter);
    } catch (NoSuchFieldException | IllegalAccessException e) {
      throw new RuntimeException("Failed to access field: " + fieldName, e);
    }
  }

  private static boolean getBooleanField(TraceIdFilter filter, String fieldName) {
    try {
      java.lang.reflect.Field field = TraceIdFilter.class.getDeclaredField(fieldName);
      field.setAccessible(true);
      return field.getBoolean(filter);
    } catch (NoSuchFieldException | IllegalAccessException e) {
      throw new RuntimeException("Failed to access field: " + fieldName, e);
    }
  }
}
