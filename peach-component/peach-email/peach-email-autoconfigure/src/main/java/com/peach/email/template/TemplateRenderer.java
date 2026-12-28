package com.peach.email.template;

import java.util.Map;


/**
 * 模板渲染接口。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/9 18:31
 */
public interface TemplateRenderer {

    /**
     * 按路径渲染模板并返回字符串
     *
     * @param templatePath 模板路径
     * @param data 业务数据
     * @return 渲染后的正文
     */
    String render(String templatePath, Map<String,Object> data);
}
