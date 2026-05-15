package com.grimoire.trace.autoconfigure;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.grimoire.trace.context.TraceConstants;

import static org.junit.jupiter.api.Assertions.*;

/**
 * @Description TraceProperties 配置类单元测试。
 * 验收标准 AC-4：配置项注解、默认值、setter 可修改性。
 *
 * @Author 涵林
 * @Date 2026/5/14 23:00
 **/
class TracePropertiesTest {

  private TraceProperties properties;

  @BeforeEach
  void setUp() {
    properties = new TraceProperties();
  }

  // ---- AC-4.1: @ConfigurationProperties 注解 ----

  @Nested
  @DisplayName("AC-4.1 @ConfigurationProperties 注解验证")
  class ConfigurationPropertiesAnnotationTest {

    @Test
    @DisplayName("类上存在 @ConfigurationProperties 注解")
    void classHasConfigurationPropertiesAnnotation() {
      assertNotNull(
          TraceProperties.class.getAnnotation(
              org.springframework.boot.context.properties.ConfigurationProperties.class),
          "TraceProperties 应带有 @ConfigurationProperties 注解"
      );
    }

    @Test
    @DisplayName("@ConfigurationProperties prefix 为 grimoire.trace")
    void annotationPrefixIsGrimoireTrace() {
      org.springframework.boot.context.properties.ConfigurationProperties annotation =
          TraceProperties.class.getAnnotation(
              org.springframework.boot.context.properties.ConfigurationProperties.class);

      assertEquals("grimoire.trace", annotation.prefix(),
          "@ConfigurationProperties 的 prefix 应为 'grimoire.trace'"
      );
    }
  }

  // ---- AC-4.2: 默认值验证 ----

  @Nested
  @DisplayName("AC-4.2 配置项默认值验证")
  class DefaultValueTest {

    @Test
    @DisplayName("requestHeaderName 默认值为 X-Trace-Id")
    void defaultRequestHeaderName() {
      assertEquals(TraceConstants.DEFAULT_REQUEST_HEADER, properties.getRequestHeaderName(),
          "requestHeaderName 默认值应与 TraceConstants.DEFAULT_REQUEST_HEADER 一致"
      );
      assertEquals("X-Trace-Id", properties.getRequestHeaderName());
    }

    @Test
    @DisplayName("responseHeaderName 默认值为 X-Trace-Id")
    void defaultResponseHeaderName() {
      assertEquals(TraceConstants.DEFAULT_RESPONSE_HEADER, properties.getResponseHeaderName(),
          "responseHeaderName 默认值应与 TraceConstants.DEFAULT_RESPONSE_HEADER 一致"
      );
      assertEquals("X-Trace-Id", properties.getResponseHeaderName());
    }

    @Test
    @DisplayName("writeResponseHeader 默认值为 true")
    void defaultWriteResponseHeader() {
      assertTrue(properties.isWriteResponseHeader(),
          "writeResponseHeader 默认值应为 true"
      );
    }

    @Test
    @DisplayName("enableFilter 默认值为 true")
    void defaultEnableFilter() {
      assertTrue(properties.isEnableFilter(),
          "enableFilter 默认值应为 true"
      );
    }

    @Test
    @DisplayName("enableAspect 默认值为 true")
    void defaultEnableAspect() {
      assertTrue(properties.isEnableAspect(),
          "enableAspect 默认值应为 true"
      );
    }
  }

  // ---- AC-4.4: setter 可修改性验证 ----

  @Nested
  @DisplayName("AC-4.4 setter 可修改所有配置项")
  class SetterModificationTest {

    @Test
    @DisplayName("setRequestHeaderName 可修改值")
    void setRequestHeaderName() {
      properties.setRequestHeaderName("X-Request-Id");
      assertEquals("X-Request-Id", properties.getRequestHeaderName());
    }

    @Test
    @DisplayName("setResponseHeaderName 可修改值")
    void setResponseHeaderName() {
      properties.setResponseHeaderName("X-Response-Id");
      assertEquals("X-Response-Id", properties.getResponseHeaderName());
    }

    @Test
    @DisplayName("setWriteResponseHeader 可修改为 false")
    void setWriteResponseHeaderFalse() {
      properties.setWriteResponseHeader(false);
      assertFalse(properties.isWriteResponseHeader());
    }

    @Test
    @DisplayName("setWriteResponseHeader 可修改为 true")
    void setWriteResponseHeaderTrue() {
      properties.setWriteResponseHeader(false);
      assertFalse(properties.isWriteResponseHeader());

      properties.setWriteResponseHeader(true);
      assertTrue(properties.isWriteResponseHeader());
    }

    @Test
    @DisplayName("setEnableFilter 可修改为 false")
    void setEnableFilterFalse() {
      properties.setEnableFilter(false);
      assertFalse(properties.isEnableFilter());
    }

    @Test
    @DisplayName("setEnableFilter 可修改为 true")
    void setEnableFilterTrue() {
      properties.setEnableFilter(false);
      assertFalse(properties.isEnableFilter());

      properties.setEnableFilter(true);
      assertTrue(properties.isEnableFilter());
    }

    @Test
    @DisplayName("setEnableAspect 可修改为 false")
    void setEnableAspectFalse() {
      properties.setEnableAspect(false);
      assertFalse(properties.isEnableAspect());
    }

    @Test
    @DisplayName("setEnableAspect 可修改为 true")
    void setEnableAspectTrue() {
      properties.setEnableAspect(false);
      assertFalse(properties.isEnableAspect());

      properties.setEnableAspect(true);
      assertTrue(properties.isEnableAspect());
    }
  }

  // ---- AC-4.3: 不依赖 javax/jakarta Servlet API ----

  @Nested
  @DisplayName("AC-4.3 纯 POJO 验证（无 Servlet 依赖）")
  class PurePojotest {

    @Test
    @DisplayName("TraceProperties 类不引用 javax.servlet 包")
    void noJavaxServletImport() throws ClassNotFoundException {
      Class<?> clazz = Class.forName("com.grimoire.trace.autoconfigure.TraceProperties");
      for (java.lang.reflect.Field field : clazz.getDeclaredFields()) {
        String typeName = field.getType().getName();
        assertFalse(typeName.startsWith("javax.servlet"),
            "TraceProperties 不应依赖 javax.servlet，但发现字段类型: " + typeName
        );
      }
    }

    @Test
    @DisplayName("TraceProperties 类不引用 jakarta.servlet 包")
    void noJakartaServletImport() throws ClassNotFoundException {
      Class<?> clazz = Class.forName("com.grimoire.trace.autoconfigure.TraceProperties");
      for (java.lang.reflect.Field field : clazz.getDeclaredFields()) {
        String typeName = field.getType().getName();
        assertFalse(typeName.startsWith("jakarta.servlet"),
            "TraceProperties 不应依赖 jakarta.servlet，但发现字段类型: " + typeName
        );
      }
    }
  }
}
