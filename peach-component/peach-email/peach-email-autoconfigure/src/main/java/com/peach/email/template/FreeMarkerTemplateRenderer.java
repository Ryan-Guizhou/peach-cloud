package com.peach.email.template;

import com.peach.email.constant.EmailConstant;
import freemarker.core.TemplateClassResolver;
import freemarker.template.Configuration;
import freemarker.template.Template;

import java.io.StringWriter;
import java.util.Map;

/**
 * 基于 FreeMarker 的模板渲染实现。
 *
 * <p>模板从 classpath 的 {@code templates} 目录加载，版本取 FreeMarker 当前版本而非硬编码，
 * 以便随依赖升级获得修复。模板对象不缓存，避免运行期修改模板后仍使用旧内容。</p>
 *
 * <p>渲染禁止访问任意 Java 类，避免模板注入执行任意代码。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/9 18:31
 */
public class FreeMarkerTemplateRenderer implements TemplateRenderer {

    private final Configuration configuration;

    /**
     * 使用默认 classpath 模板目录创建渲染器。
     */
    public FreeMarkerTemplateRenderer() {
        this(FreeMarkerTemplateRenderer.class.getClassLoader());
    }

    /**
     * 使用指定类加载器加载模板，便于业务在自己的依赖中提供模板。
     *
     * @param classLoader 模板资源类加载器
     */
    public FreeMarkerTemplateRenderer(ClassLoader classLoader) {
        this.configuration = new Configuration(Configuration.VERSION_2_3_34);
        this.configuration.setDefaultEncoding(EmailConstant.TEMPLATES_ENCODING);
        this.configuration.setNewBuiltinClassResolver(TemplateClassResolver.SAFER_RESOLVER);
        this.configuration.setClassLoaderForTemplateLoading(classLoader, EmailConstant.TEMPLATES_PATH);
    }

    /**
     * 将业务数据渲染为邮件正文。
     *
     * @param templatePath 模板路径
     * @param data 业务数据
     * @return 渲染后的邮件正文
     */
    @Override
    public String render(String templatePath, Map<String, Object> data) {
        try {
            Template template = configuration.getTemplate(templatePath);
            StringWriter writer = new StringWriter();
            template.process(data, writer);
            return writer.toString();
        } catch (Exception exception) {
            throw new IllegalStateException("Email template rendering failed: " + templatePath, exception);
        }
    }
}
