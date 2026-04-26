package com.grimoire.trace.dubbo;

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

/**
 * @Description Dubbo 3.x Filter，自动在 Consumer 和 Provider 之间传递 traceId。
 * @Author 涵林
 * @Date 2026/4/25 18:30
 **/
@Activate(group = {CommonConstants.PROVIDER, CommonConstants.CONSUMER})
public class ApacheDubboTraceFilter implements Filter {

    @Override
    public Result invoke(Invoker<?> invoker, Invocation invocation) throws RpcException {
        boolean isConsumer = RpcContext.getContext().isConsumerSide();

        if (isConsumer) {
            String traceId = TraceContext.current();
            if (traceId != null) {
                invocation.setAttachment(TraceConstants.TRACE_ID_KEY, traceId);
            }
        } else {
            String traceId = invocation.getAttachment(TraceConstants.TRACE_ID_KEY);
            if (traceId != null && !traceId.isEmpty()) {
                TraceContext.init(traceId);
            } else {
                TraceContext.init();
            }
        }

        try {
            Result result = invoker.invoke(invocation);
            // Provider 将 traceId 写回响应，让 Consumer 端能获取到
            if (!isConsumer) {
                RpcContext.getServerContext().setAttachment(TraceConstants.TRACE_ID_KEY, TraceContext.current());
            }
            return result;
        } finally {
            if (!isConsumer) {
                TraceContext.clear();
            }
        }
    }
}
