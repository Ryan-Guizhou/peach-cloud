package com.peach.email.router;

import com.peach.email.core.EmailContext;
import com.peach.email.core.EmailMessage;
import com.peach.email.core.EmailTransport;
import com.peach.email.core.SendResult;
import com.peach.email.core.TransportStatus;
import com.peach.email.enums.MailFailureKind;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 提供商路由器：维护可用的传输实现、上下文与优先级。
 *
 * <p>注册内容由自动配置在启动时一次性解析完成，运行期不再做 SPI 查找或配置读取，
 * 因此 {@link #getProviderNames()} 返回的集合是稳定的发送候选。优先级数值越小越靠前。</p>
 *
 * <p>未注册任何提供商时路由为空，发送会返回明确的永久失败，而不是抛出异常或静默丢弃。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/9 15:43
 */
@Slf4j
public class ProviderRouter {

    /**
     * 未显式指定优先级时使用的默认值。
     */
    private static final int DEFAULT_PRIORITY = 100;

    /**
     * 提供商名称到传输实现的映射。
     */
    private final Map<String, EmailTransport> transports = new LinkedHashMap<String, EmailTransport>();

    /**
     * 提供商名称到连接上下文的映射。
     */
    private final Map<String, EmailContext> contexts = new LinkedHashMap<String, EmailContext>();

    /**
     * 提供商优先级，值越小优先级越高。
     */
    private final Map<String, Integer> priorities = new LinkedHashMap<String, Integer>();

    /**
     * 注册一个可用的提供商。
     *
     * @param name 提供商别名
     * @param transport 传输实现
     * @param context 连接上下文
     * @param priority 路由优先级，允许为空
     */
    public void register(String name, EmailTransport transport, EmailContext context, Integer priority) {
        transports.put(name, transport);
        contexts.put(name, context);
        priorities.put(name, priority == null ? DEFAULT_PRIORITY : priority);
    }

    /**
     * 设置提供商优先级，值越小越优先。
     *
     * @param name 提供商别名
     * @param priority 优先级
     */
    public void setPriority(String name, int priority) {
        priorities.put(name, priority);
    }

    /**
     * 获取提供商优先级。
     *
     * @param name 提供商别名
     * @return 优先级；未注册时返回 {@code null}
     */
    public Integer getPriority(String name) {
        return priorities.get(name);
    }

    /**
     * 获取全部已注册提供商的名称。
     *
     * @return 已注册提供商名称
     */
    public Collection<String> getProviderNames() {
        return transports.keySet();
    }

    /**
     * 获取指定提供商的传输实现。
     *
     * @param name 提供商别名
     * @return 传输实现；未注册时返回 {@code null}
     */
    public EmailTransport getTransport(String name) {
        return transports.get(name);
    }

    /**
     * 获取指定提供商的连接上下文。
     *
     * @param name 提供商别名
     * @return 连接上下文；未注册时返回 {@code null}
     */
    public EmailContext getContext(String name) {
        return contexts.get(name);
    }

    /**
     * 判断提供商是否已完成注册。
     *
     * @param name 提供商别名
     * @return 传输与上下文都存在时返回 {@code true}
     */
    public boolean isRegistered(String name) {
        return transports.containsKey(name) && contexts.containsKey(name);
    }

    /**
     * 按名称直接发送，不经过重试、幂等与故障转移。
     *
     * @param name 提供商别名
     * @param message 邮件内容
     * @return 投递回执
     * @throws IllegalStateException 提供商未注册时抛出
     */
    public SendResult send(String name, EmailMessage message) {
        EmailTransport transport = transports.get(name);
        EmailContext context = contexts.get(name);
        if (transport == null || context == null) {
            log.warn("Email provider not configured, provider={}", name);
            throw new IllegalStateException("provider not configured: " + name);
        }
        return transport.send(message, context);
    }

    /**
     * 校验指定提供商当前是否可用。
     *
     * @param name 提供商别名
     * @return 校验结果；提供商未注册时返回永久失败
     */
    public TransportStatus verify(String name) {
        EmailTransport transport = transports.get(name);
        EmailContext context = contexts.get(name);
        if (transport == null || context == null) {
            return TransportStatus.unavailable(MailFailureKind.PERMANENT_BEFORE_SEND,
                    "provider not configured: " + name, 0L);
        }
        return transport.verify(context);
    }

    /**
     * 校验全部已注册提供商，按优先级顺序返回。
     *
     * @return 提供商别名到校验结果的有序映射
     */
    public Map<String, TransportStatus> verifyAll() {
        Map<String, TransportStatus> statuses = new LinkedHashMap<String, TransportStatus>();
        for (String name : orderByPriority(null)) {
            statuses.put(name, verify(name));
        }
        return statuses;
    }

    /**
     * 按优先级排序候选提供商。
     *
     * <p>只保留已同时注册传输与上下文的名称，未注册的名称被剔除，
     * 避免把缺少凭据的提供商当作故障转移候选。</p>
     *
     * @param candidates 候选名称；为空时使用全部已注册提供商
     * @return 按优先级升序排列的提供商名称
     */
    public List<String> orderByPriority(Collection<String> candidates) {
        Collection<String> names = candidates == null || candidates.isEmpty()
                ? transports.keySet()
                : candidates;
        List<String> ordered = new ArrayList<String>();
        for (String name : names) {
            if (isRegistered(name) && !ordered.contains(name)) {
                ordered.add(name);
            }
        }
        ordered.sort(Comparator.comparingInt(
                name -> priorities.getOrDefault(name, DEFAULT_PRIORITY)));
        return ordered;
    }
}
