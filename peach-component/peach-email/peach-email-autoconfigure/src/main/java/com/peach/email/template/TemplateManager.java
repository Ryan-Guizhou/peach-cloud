package com.peach.email.template;

import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;

/**
 * 模板管理器：聚合业务注入、SPI 与内置解析器，委托渲染器输出正文。
 *
 * <p>解析顺序为业务注入、SPI 注册、内置解析器，取首个返回非空白路径的结果。
 * 内置解析器只注册一次，避免与 SPI 重复注册导致同一模板被解析两次。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/9 18:31
 */
@Slf4j
public class TemplateManager {

    private final TemplateRenderer renderer;

    private final List<TemplateResolver> resolvers = new ArrayList<TemplateResolver>();

    /**
     * 关联模板来源与渲染实现。
     *
     * @param renderer 模板渲染器
     * @param extraResolvers 业务注入的附加解析器，允许为空
     */
    public TemplateManager(TemplateRenderer renderer, List<TemplateResolver> extraResolvers) {
        this.renderer = renderer;
        if (extraResolvers != null && !extraResolvers.isEmpty()) {
            resolvers.addAll(extraResolvers);
        }
        ServiceLoader<TemplateResolver> loader = ServiceLoader.load(TemplateResolver.class);
        Iterator<TemplateResolver> iterator = loader.iterator();
        while (iterator.hasNext()) {
            resolvers.add(iterator.next());
        }
        resolvers.add(new DefaultTemplateResolver());
    }

    /**
     * 通过模板标识渲染正文。
     *
     * @param templateId 模板标识
     * @param data 模板数据
     * @return 渲染结果
     * @throws IllegalArgumentException 模板标识无法解析时抛出
     */
    public String renderById(String templateId, Map<String, Object> data) {
        String path = resolve(templateId);
        if (path == null) {
            log.warn("Email template not found, templateId={}", templateId);
            throw new IllegalArgumentException("Template id not found");
        }
        return renderer.render(path, data);
    }

    /**
     * 按解析器顺序查找首个有效模板路径。
     *
     * @param templateId 模板标识
     * @return 模板路径；全部未命中时返回 {@code null}
     */
    private String resolve(String templateId) {
        for (TemplateResolver resolver : resolvers) {
            String path = resolver.resolve(templateId);
            if (path != null && !path.isBlank()) {
                return path;
            }
        }
        return null;
    }
}
