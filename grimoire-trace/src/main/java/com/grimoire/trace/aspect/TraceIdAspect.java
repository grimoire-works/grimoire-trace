package com.grimoire.trace.aspect;

import com.grimoire.trace.context.TraceContext;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;

/**
 * @Description TraceId AOP 切面，自动为 @Scheduled 方法和 Consumer 组件注入 traceId。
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
     * Consumer 方法执行前，如果当前没有 traceId 则初始化。
     */
    @Before("consumerMethods()")
    public void beforeConsumer() {
        if (!TraceContext.hasTraceId()) {
            TraceContext.init();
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
}
