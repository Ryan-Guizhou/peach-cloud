package com.peach.email.router;

import com.peach.email.core.EmailContext;
import com.peach.email.core.EmailTransport;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 提供商注册表：维护传输实现、连接上下文与优先级，并给出候选顺序。
 *
 * <p>本类只负责注册与查询，不执行发送。投递由调用方按候选顺序取传输后自行调用，
 * 这样路由不依赖邮件内容，也便于在投递前后插入幂等、重试与结果分类。</p>
 *
 * <p>注册内容由自动配置在启动时一次性解析完成，运行期不再做配置读取，
 * 因此返回的候选集合是稳定的。优先级数值越小越靠前。</p>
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
        if (ordered.isEmpty()) {
            log.warn("No email provider is registered, candidates={}", names);
        }
        return ordered;
    }
}
