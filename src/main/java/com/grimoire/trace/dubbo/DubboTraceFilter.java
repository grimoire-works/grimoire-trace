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
            String outgoingTraceId = TraceContext.current();
            if (outgoingTraceId != null) {
                // dubbo 2.6.x 的 Invocation 接口未提供 setAttachment，必须直接操作底层 Map
                invocation.getAttachments().put(TraceConstants.TRACE_ID_KEY, outgoingTraceId);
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
            // dubbo 2.6.x 没有 RpcContext.getServerContext()，通过 getContext() 写响应附件
            RpcContext.getContext().setAttachment(TraceConstants.TRACE_ID_KEY, providerTraceId);
            return result;
        } finally {
            TraceContext.clear();
        }
    }
}
