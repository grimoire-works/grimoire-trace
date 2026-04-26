package com.grimoire.trace.interceptor;

import com.grimoire.trace.context.TraceContext;
import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;

/**
 * @Description 编程式方法拦截器，为目标方法自动注入 traceId。
 * @Author 涵林
 * @Date 2026/4/25 17:30
 **/
public class TraceIdMethodInterceptor implements MethodInterceptor {

    @Override
    public Object invoke(MethodInvocation invocation) throws Throwable {
        if (!TraceContext.hasTraceId()) {
            TraceContext.init();
        }
        return invocation.proceed();
    }
}
