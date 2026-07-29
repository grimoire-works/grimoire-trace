# Grimoire Trace

轻量级分布式链路追踪 SDK，基于 `TransmittableThreadLocal` + SLF4J MDC 实现 traceId 的跨线程传播。

> **版本说明**：`1.x.x` 版本面向 Spring Boot 2.x + javax Servlet + Java 8。如需 Spring Boot 3.x + Jakarta Servlet + Java 17，请使用 `2.x.x` 版本（`main` 分支）。

## Maven

```xml
<dependency>
    <groupId>io.github.grimoire-works</groupId>
    <artifactId>grimoire-trace</artifactId>
    <version>1.1.0</version>
</dependency>
```

## Spring Boot 自动配置

引入依赖后，Filter 和 AOP 切面自动注册，零配置即可使用。

### 默认行为

| 组件 | 默认状态 | 说明 |
|------|---------|------|
| TraceIdFilter | 启用 | 从请求 header 提取/生成 traceId，写入响应 header |
| TraceIdAspect | 启用 | 为 `@Scheduled`、`Consumer`、`@EventListener` 注入 traceId |

### 自定义配置

在 `application.yml` 中覆盖默认值：

```yaml
grimoire:
  trace:
    # 全局开关，设为 false 关闭所有自动配置
    enabled: true
    # 从哪个请求 header 读取 traceId
    request-header-name: X-Trace-Id
    # 写入哪个响应 header
    response-header-name: X-Trace-Id
    # 是否将 traceId 写入响应 header
    write-response-header: true
    # 是否注册 Servlet Filter
    enable-filter: true
    # 是否注册 AOP 切面
    enable-aspect: true
```

## 核心 API：TraceContext

`TraceContext` 是整个 SDK 的核心入口，负责 traceId 的生成、存储、获取和清除。它基于 `TransmittableThreadLocal` 实现跨线程传播，同时自动同步到 SLF4J MDC，让你在日志中直接看到 traceId。

### API 说明

| 方法 | 说明 |
|------|------|
| `TraceContext.init()` | 生成新的 traceId，存入当前线程上下文和 MDC |
| `TraceContext.init(String)` | 使用指定的 traceId（如从上游传递过来） |
| `TraceContext.current()` | 获取当前线程的 traceId，未设置则返回 null |
| `TraceContext.hasTraceId()` | 当前线程是否已有 traceId |
| `TraceContext.clear()` | 清除当前线程的 traceId 和 MDC |
| `TraceContext.setGenerator(TraceIdGenerator)` | 替换 traceId 生成策略 |

### 典型使用场景

**1. HTTP 请求入口 — 自动处理**

```java
// 引入 grimoire-trace 依赖后，TraceIdFilter 自动生效
// Filter 从请求 header 读取 traceId，不存在则自动生成
// 请求结束后自动清理，无需手动调用
```

**2. 手动初始化 — 非请求场景**

```java
// 定时任务、消息消费等场景
TraceContext.init();
try {
    // 业务逻辑中任意位置都能通过 TraceContext.current() 获取 traceId
    doSomething();
} finally {
    TraceContext.clear();
}
```

**3. 链路传递 — 将 traceId 传给下游**

```java
// 当前服务获取 traceId，通过 HTTP header 传给下游服务
String traceId = TraceContext.current();
httpRequest.setHeader("X-Trace-Id", traceId);

// 下游服务接收到后初始化
TraceContext.init(incomingTraceId);
```

**4. 自定义生成策略**

```java
// 默认使用 UUID，可替换为自定义策略
TraceContext.setGenerator(() -> "my-prefix-" + System.nanoTime());
```

## 日志集成

traceId 自动写入 SLF4J MDC，key 为 `traceId`。在日志配置中引用即可：

```xml
<!-- logback.xml -->
<pattern>%d{yyyy-MM-dd HH:mm:ss} [%thread] [traceId=%X{traceId}] %-5level %logger - %msg%n</pattern>
```

## AOP 切面（Spring）

自动配置默认启用。如需手动注册：

```java
@Configuration
@EnableAspectJAutoProxy
public class TraceIdConfig {
    @Bean
    public TraceIdAspect traceIdAspect() {
        return new TraceIdAspect();
    }
}
```

自动生效场景：
- `@Scheduled` 方法：执行前 init，执行后 clear
- `@Component` 类名以 `Consumer` 结尾的 public 方法：执行前 init（如果无 traceId）
- `@EventListener` 方法：从 `TraceAwareEvent` 参数中提取 traceId 并 init，执行后 clear

## Spring Event 集成

异步事件监听器（`@Async` + `@EventListener`）会切换线程，导致 `TransmittableThreadLocal` 无法自动传播 traceId。通过让事件对象携带 traceId，切面自动在监听端恢复上下文。

**使用步骤：**
1. 事件类继承 `AbstractTraceAwareEvent`（或实现 `TraceAwareEvent` 接口）
2. 发布和监听事件，无需额外代码

### 方式一：继承 AbstractTraceAwareEvent（推荐）

没有自己的 event 基类时，直接继承即可：

```java
// 定义事件 —— 构造时自动捕获当前线程的 traceId
public class OrderCreatedEvent extends AbstractTraceAwareEvent {
    private final Long orderId;

    public OrderCreatedEvent(Long orderId) {
        super(orderId);  // 自动捕获 traceId
        this.orderId = orderId;
    }

    public Long getOrderId() { return orderId; }
}

// 发布
@Autowired
private ApplicationEventPublisher publisher;

public void createOrder(Long orderId) {
    publisher.publishEvent(new OrderCreatedEvent(orderId));
}

// 监听（同步/异步都行，traceId 自动恢复）
@Component
public class OrderListener {

    @EventListener
    public void onOrderCreated(OrderCreatedEvent event) {
        // traceId 已自动设置
        log.info("处理订单, orderId={}", event.getOrderId());
    }

    @Async
    @EventListener
    public void onOrderCreatedAsync(OrderCreatedEvent event) {
        // 异步线程同样能拿到正确的 traceId
        log.info("异步处理订单, orderId={}", event.getOrderId());
    }
}
```

### 方式二：实现 TraceAwareEvent 接口

已有自己的 event 基类、无法再继承 `AbstractTraceAwareEvent` 时使用。需要手动在构造时捕获 traceId：

```java
public class OrderCreatedEvent extends YourBaseEvent implements TraceAwareEvent {
    private String traceId;
    private final Long orderId;

    public OrderCreatedEvent(Long orderId) {
        this.traceId = TraceContext.current();  // 手动捕获
        this.orderId = orderId;
    }

    @Override
    public String getTraceId() { return traceId; }

    @Override
    public void setTraceId(String traceId) { this.traceId = traceId; }

    public Long getOrderId() { return orderId; }
}
```

监听器写法与方式一完全相同，无需任何改动。

## Dubbo Filter

通过 Dubbo SPI 自动激活，无需额外配置。**本分支（spring-boot-2.x）内置支持 Alibaba Dubbo 2.6.x**（`com.alibaba.dubbo`）。

工作流程：
- **Consumer 端**：调用前自动将 `TraceContext.current()` 写入 Dubbo attachment；若调用前线程无 traceId（定时任务/异步线程场景），调用返回后从响应 attachment 拾取 Provider 回写的 traceId
- **Provider 端**：收到请求后从 attachment 取出 traceId（非法字符自动降级为新生成），调用 `TraceContext.init()`；处理完后将 traceId 写回响应 attachment；请求结束后自动 `clear()`

用户只需引入 `grimoire-trace` 依赖，Filter 通过 `@Activate` 自动生效。

### 使用 Apache Dubbo 3.x（org.apache.dubbo）？

本分支不内置 Apache Dubbo 3.x Filter，避免依赖混入。如需在 Spring Boot 2.x + Apache Dubbo 3.x 项目中使用，可参考以下自定义 Filter（拷贝到项目内即可，SDK 的 `TraceContext` 已经做好线程模型与校验）：

```java
package com.yourcompany.trace;

import com.grimoire.trace.context.TraceConstants;
import com.grimoire.trace.context.TraceContext;
import org.apache.dubbo.common.constants.CommonConstants;
import org.apache.dubbo.common.extension.Activate;
import org.apache.dubbo.rpc.Filter;
import org.apache.dubbo.rpc.Invocation;
import org.apache.dubbo.rpc.Invoker;
import org.apache.dubbo.rpc.Result;
import org.apache.dubbo.rpc.RpcContext;
import org.apache.dubbo.rpc.RpcException;

@Activate(group = {CommonConstants.PROVIDER, CommonConstants.CONSUMER})
public class ApacheDubboTraceFilter implements Filter {

    @Override
    public Result invoke(Invoker<?> invoker, Invocation invocation) throws RpcException {
        boolean isConsumer = RpcContext.getContext().isConsumerSide();

        if (isConsumer) {
            String outgoingTraceId = TraceContext.current();
            if (outgoingTraceId != null) {
                invocation.setAttachment(TraceConstants.TRACE_ID_KEY, outgoingTraceId);
            }
            Result result = invoker.invoke(invocation);
            if (outgoingTraceId == null) {
                String responseTraceId = result.getAttachment(TraceConstants.TRACE_ID_KEY);
                if (responseTraceId != null && !responseTraceId.isEmpty()) {
                    try {
                        TraceContext.init(responseTraceId);
                    } catch (IllegalArgumentException ignored) {
                        // Provider 回写的 traceId 非法时直接放弃
                    }
                }
            }
            return result;
        }

        // Provider 端
        String incoming = invocation.getAttachment(TraceConstants.TRACE_ID_KEY);
        String providerTraceId;
        if (incoming != null && !incoming.isEmpty()) {
            try {
                TraceContext.init(incoming);
                providerTraceId = incoming;
            } catch (IllegalArgumentException e) {
                providerTraceId = TraceContext.init();
            }
        } else {
            providerTraceId = TraceContext.init();
        }

        try {
            Result result = invoker.invoke(invocation);
            RpcContext.getServerContext().setAttachment(TraceConstants.TRACE_ID_KEY, providerTraceId);
            return result;
        } finally {
            TraceContext.clear();
        }
    }
}
```

并在项目 `src/main/resources/META-INF/dubbo/org.apache.dubbo.rpc.Filter` 注册：

```
apacheDubboTrace=com.yourcompany.trace.ApacheDubboTraceFilter
```

## 环境要求

- Java 8+
- Spring Boot 2.x（可选，自动配置需要）
- SLF4J 1.7.x（provided）
- javax Servlet API 3.1+（可选，Filter 需要）
- Spring Framework 5.x（可选，AOP 需要）
- AspectJ（可选，AOP 需要）
- Alibaba Dubbo 2.6.x（可选，内置 Dubbo Filter 需要）

## 许可证

[Apache License 2.0](LICENSE)
