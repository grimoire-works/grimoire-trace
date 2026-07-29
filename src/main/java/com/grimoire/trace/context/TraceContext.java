package com.grimoire.trace.context;

import com.alibaba.ttl.TransmittableThreadLocal;
import com.grimoire.trace.generator.TraceIdGenerator;
import com.grimoire.trace.generator.UuidTraceIdGenerator;
import org.slf4j.MDC;

import java.util.regex.Pattern;

/**
 * @Description 分布式链路追踪上下文，基于 TransmittableThreadLocal + MDC 管理当前线程的 traceId。
 * @Author 涵林
 * @Date 2026/4/25 17:30
 **/
public final class TraceContext {

    /**
     * traceId 允许的最大长度。
     */
    private static final int MAX_TRACE_ID_LENGTH = 128;

    /**
     * traceId 合法字符集：字母、数字、下划线、短横线、冒号、点。
     * 用于防御日志注入（拒绝 \r\n 等控制字符）。
     */
    private static final Pattern VALID_TRACE_ID = Pattern.compile("^[A-Za-z0-9_.\\-:]{1," + MAX_TRACE_ID_LENGTH + "}$");

    private static final TransmittableThreadLocal<String> HOLDER = new TransmittableThreadLocal<>();

    private static volatile TraceIdGenerator generator = new UuidTraceIdGenerator();

    private TraceContext() {
    }

    /**
     * 替换 traceId 生成器策略。
     *
     * @param gen 新的生成器，不能为 null
     */
    public static void setGenerator(TraceIdGenerator gen) {
        if (gen == null) {
            throw new IllegalArgumentException("TraceIdGenerator must not be null");
        }
        generator = gen;
    }

    /**
     * 生成新的 traceId 并设置到当前线程上下文。
     * <p>
     * 同时写入 {@link MDC}，key 为 {@link TraceConstants#TRACE_ID_KEY}。
     *
     * @return 生成的 traceId
     */
    public static String init() {
        String traceId = generator.generate();
        setInternal(traceId);
        return traceId;
    }

    /**
     * 使用指定的 traceId 设置到当前线程上下文。
     * <p>
     * traceId 必须通过合法性校验（长度 ≤ {@value #MAX_TRACE_ID_LENGTH}，仅允许字母、数字、
     * 下划线、短横线、冒号、点），以防御通过 HTTP Header / RPC attachment 注入控制字符
     * 导致的日志伪造攻击。
     *
     * @param traceId 要设置的 traceId，不能为 null 或空
     * @return 设置的 traceId
     * @throws IllegalArgumentException 当 traceId 为 null/空或包含非法字符时抛出
     */
    public static String init(String traceId) {
        if (traceId == null || traceId.isEmpty()) {
            throw new IllegalArgumentException("traceId must not be null or empty");
        }
        if (!VALID_TRACE_ID.matcher(traceId).matches()) {
            throw new IllegalArgumentException(
                    "traceId contains invalid characters or exceeds max length " + MAX_TRACE_ID_LENGTH
                            + " (actual length=" + traceId.length() + ")");
        }
        setInternal(traceId);
        return traceId;
    }

    /**
     * 获取当前线程的 traceId。
     *
     * @return 当前 traceId，如果未设置则返回 null
     */
    public static String current() {
        return HOLDER.get();
    }

    /**
     * 当前线程是否已有 traceId。
     *
     * @return 如果已设置 traceId 返回 true
     */
    public static boolean hasTraceId() {
        return HOLDER.get() != null;
    }

    /**
     * 清除当前线程的 traceId。
     * <p>
     * 同时从 {@link MDC} 中移除。
     */
    public static void clear() {
        HOLDER.remove();
        MDC.remove(TraceConstants.TRACE_ID_KEY);
    }

    private static void setInternal(String traceId) {
        HOLDER.set(traceId);
        MDC.put(TraceConstants.TRACE_ID_KEY, traceId);
    }
}
