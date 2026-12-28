package com.peach.email.template;


/**
 * 模板解析接口：将模板ID解析为classpath路径。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/9 18:31
 */
public interface TemplateResolver {

    /**
     * 根据模板ID返回classpath路径，无法解析时返回null
     *
     * @param templateId 模板标识
     * @return 解析到的模板
     */
    String resolve(String templateId);
}
