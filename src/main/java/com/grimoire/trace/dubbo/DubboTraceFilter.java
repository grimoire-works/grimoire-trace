package com.grimoire.trace.dubbo;

import com.grimoire.trace.context.TraceConstants;
import com.grimoire.trace.context.TraceContext;
import com.alibaba.dubbo.common.Constants;
import com.alibaba.dubbo.common.extension.Activate;
import com.alibaba.dubbo.rpc.Filter;
import com.alibaba.dubbo.rpc.Invocation;
import com.alibaba.dubbo.rpc.Invoker;
import com.alibaba.dubbo.rpc.Result;
import com.alibaba.dubbo.rpc.RpcContext;
import com.alibaba.dubbo.rpc.RpcException;

/**
 * @Description Dubbo 2.x Filter，自动在 Consumer 和 Provider 之间传递 traceId。
 * @Author 涵林
 * @Date 2026/4/25 18:30
 **/
@Activate(group = {Constants.PROVIDER, Constants.CONSUMER})
public class DubboTraceFilter implements Filter {

    @Override
    public Result invoke(Invoker<?> invoker, Invocation invocation) throws RpcException {
        boolean isConsumer = RpcContext.getContext().isConsumerSide();

        if (isConsumer) {
            String traceId = TraceContext.current();
            if (traceId != null) {
                invocation.getAttachments().put(TraceConstants.TRACE_ID_KEY, traceId);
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
                RpcContext.getContext().setAttachment(TraceConstants.TRACE_ID_KEY, TraceContext.current());
            }
            return result;
        } finally {
            if (!isConsumer) {
                TraceContext.clear();
            }
        }
    }
}
