package com.grimoire.trace.aspect;

import com.grimoire.trace.context.TraceContext;
import com.grimoire.trace.event.TraceAwareEvent;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;

/**
 * @Description TraceId AOP 切面，自动为 @Scheduled 方法、Consumer 组件、@EventListener 方法注入 traceId。
 * @Author 涵林
 * @Date 2026/4/25 17:30
 **/
@Aspect
public class TraceIdAspect {

    /**
     * 匹配 {@code @Component} 注解的类中，类名以 "Consumer" 结尾的 public 方法。
     */
    @Pointcut("@within(org.springframework.stereotype.Component) " +
              "&& execution(public * *..*Consumer.*(..))")
    public void consumerMethods() {
    }

    /**
     * 匹配带有 {@code @Scheduled} 注解的方法。
     */
    @Pointcut("@annotation(org.springframework.scheduling.annotation.Scheduled)")
    public void scheduledMethods() {
    }

    /**
     * 匹配带有 {@code @EventListener} 注解的方法。
     */
    @Pointcut("@annotation(org.springframework.context.event.EventListener)")
    public void eventListenerMethods() {
    }

    /**
     * Consumer 方法执行环绕：如果当前没有 traceId 则初始化，并在执行后由本切面清理。
     * <p>
     * 仅清理本切面生成的 traceId；若调用前已有 traceId（由外层 Filter 等设置），则保留不动，
     * 生命周期仍由外层管理。
     *
     * @param pjp 连接点
     * @return 目标方法返回值
     * @throws Throwable 目标方法抛出的异常
     */
    @Around("consumerMethods()")
    public Object aroundConsumer(ProceedingJoinPoint pjp) throws Throwable {
        boolean initiatedHere = !TraceContext.hasTraceId();
        if (initiatedHere) {
            TraceContext.init();
        }
        try {
            return pjp.proceed();
        } finally {
            if (initiatedHere) {
                TraceContext.clear();
            }
        }
    }

    /**
     * Scheduled 方法执行环绕，初始化 traceId 并在执行后清理。
     */
    @Around("scheduledMethods()")
    public Object aroundScheduled(ProceedingJoinPoint pjp) throws Throwable {
        TraceContext.init();
        try {
            return pjp.proceed();
        } finally {
            TraceContext.clear();
        }
    }

    /**
     * EventListener 方法执行环绕，从 {@link TraceAwareEvent} 参数中提取 traceId 并设置到上下文，执行后清理。
     * <p>
     * 如果方法参数中不包含 TraceAwareEvent，或事件中的 traceId 为 null，则不做任何操作。
     */
    @Around("eventListenerMethods()")
    public Object aroundEventListener(ProceedingJoinPoint pjp) throws Throwable {
        String traceId = extractTraceId(pjp.getArgs());
        if (traceId == null) {
            return pjp.proceed();
        }
        TraceContext.init(traceId);
        try {
            return pjp.proceed();
        } finally {
            TraceContext.clear();
        }
    }

    private String extractTraceId(Object[] args) {
        if (args == null) {
            return null;
        }
        for (Object arg : args) {
            if (arg instanceof TraceAwareEvent) {
                return ((TraceAwareEvent) arg).getTraceId();
            }
        }
        return null;
    }
}
