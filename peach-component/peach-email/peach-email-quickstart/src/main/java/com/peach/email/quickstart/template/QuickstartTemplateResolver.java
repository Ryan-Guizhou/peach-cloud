package com.peach.email.quickstart.template;

import com.peach.email.template.TemplateResolver;

/**
 * 通过 ServiceLoader 注册业务模板标识，未知标识交给后续解析器。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10 00:00
 */
public class QuickstartTemplateResolver implements TemplateResolver {

    @Override
    public String resolve(String templateId) {
        return "quickstart-notice".equals(templateId) ? "quickstart-notice.ftl" : null;
    }
}
