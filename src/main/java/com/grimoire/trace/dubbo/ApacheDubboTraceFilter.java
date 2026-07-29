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
            String outgoingTraceId = TraceContext.current();
            if (outgoingTraceId != null) {
                invocation.setAttachment(TraceConstants.TRACE_ID_KEY, outgoingTraceId);
            }
            Result result = invoker.invoke(invocation);
            // 若调用前没有 traceId（如定时任务、异步线程场景），尝试拾取 Provider 回写的 traceId
            if (outgoingTraceId == null) {
                String responseTraceId = result.getAttachment(TraceConstants.TRACE_ID_KEY);
                if (responseTraceId != null && !responseTraceId.isEmpty()) {
                    try {
                        TraceContext.init(responseTraceId);
                    } catch (IllegalArgumentException ignored) {
                        // Provider 回写的 traceId 非法时直接放弃，保持当前（无）状态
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
                // 非法 traceId 降级为新生成
                providerTraceId = TraceContext.init();
            }
        } else {
            providerTraceId = TraceContext.init();
        }

        try {
            Result result = invoker.invoke(invocation);
            // Provider 将 traceId 写入 server context 响应附件，让 Consumer 端能获取到
            RpcContext.getServerContext().setAttachment(TraceConstants.TRACE_ID_KEY, providerTraceId);
            return result;
        } finally {
            TraceContext.clear();
        }
    }
}
