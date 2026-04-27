# Grimoire Trace

轻量级分布式链路追踪 SDK，基于 `TransmittableThreadLocal` + SLF4J MDC 实现 traceId 的跨线程传播。

## Maven

```xml
<dependency>
    <groupId>io.github.grimoire-works</groupId>
    <artifactId>grimoire-trace</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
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

**1. HTTP 请求入口 — 生成或接收 traceId**

```java
// 配合 TraceIdFilter 自动完成，无需手动调用
// Filter 会从请求 header 读取 traceId，不存在则自动生成
// 请求结束后自动清理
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

## Servlet Filter

Web 应用中通过 `TraceIdFilter` 自动处理 HTTP 请求的 traceId：

```java
// Spring Boot 注册方式
@Bean
public FilterRegistrationBean<TraceIdFilter> traceIdFilter() {
    FilterRegistrationBean<TraceIdFilter> registration = new FilterRegistrationBean<>();
    registration.setFilter(new TraceIdFilter());
    registration.addUrlPatterns("/*");
    registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
    return registration;
}

// 自定义 header 名
new TraceIdFilter("X-Request-Id", "X-Response-Id", true);
```

Filter 工作流程：
1. 从请求 header（默认 `X-Trace-Id`）读取 traceId
2. 不存在则自动生成
3. 将 traceId 写入响应 header
4. 请求结束后自动清理上下文

## 日志集成

traceId 自动写入 SLF4J MDC，key 为 `traceId`。在日志配置中引用即可：

```xml
<!-- logback.xml -->
<pattern>%d{yyyy-MM-dd HH:mm:ss} [%thread] [traceId=%X{traceId}] %-5level %logger - %msg%n</pattern>
```

## AOP 切面（Spring）

通过 `TraceIdAspect` 自动为特定场景注入 traceId：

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

通过 Dubbo SPI 自动激活，无需额外配置。支持 Dubbo 2.6.x（`com.alibaba.dubbo`）和 Dubbo 2.7.x+/3.x（`org.apache.dubbo`）。

工作流程：
- **Consumer 端**：调用前自动将 `TraceContext.current()` 写入 Dubbo attachment
- **Provider 端**：收到请求后从 attachment 取出 traceId，调用 `TraceContext.init()`；处理完后将 traceId 写回响应 attachment；请求结束后自动 `clear()`

用户只需引入 `grimoire-trace` 依赖，Filter 通过 `@Activate` 自动生效。

## 编程式方法拦截器

适用于需要精确控制拦截范围的场景：

```java
@Bean
public Advisor traceIdAdvisor() {
    DefaultPointcutAdvisor advisor = new DefaultPointcutAdvisor();
    advisor.setAdvice(new TraceIdMethodInterceptor());
    advisor.setPointcut(new AnnotationMatchingPointcut(null, MyTrace.class));
    return advisor;
}
```

## 环境要求

- Java 8+
- SLF4J 1.7.x / 2.x（provided）
- Servlet API 3.1+（可选，Filter 需要）
- Spring Framework 5.x（可选，AOP 需要）
- AspectJ（可选，AOP 需要）
- Dubbo 2.6.x / 2.7.x+ / 3.x（可选，Dubbo Filter 需要）

## 许可证

[Apache License 2.0](LICENSE)
