package com.peach.email.template;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * 守住模板解析链的有效路径、空结果回退和未知标识失败契约。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10 00:00
 */
class TemplateManagerTest {

    /**
     * 验证优先使用首个非空模板路径。
     */
    @Test
    void shouldRenderFirstNonBlankResolvedPath() {
        AtomicReference<String> renderedPath = new AtomicReference<>();
        TemplateManager manager = new TemplateManager((templatePath, data) -> {
            renderedPath.set(templatePath);
            return String.valueOf(data.get("name"));
        }, List.of(id -> null, id -> " ", id -> "notice.ftl", id -> "other.ftl"));

        assertThat(manager.renderById("notice", Map.of("name", "Peach"))).isEqualTo("Peach");
        assertThat(renderedPath.get()).isEqualTo("notice.ftl");
    }

    /**
     * 验证模板回退到内置资源。
     */
    @Test
    void shouldFallBackToBuiltInTemplate() {
        TemplateManager manager = new TemplateManager((templatePath, data) -> templatePath,
                List.of(id -> ""));

        assertThat(manager.renderById("birthday", Map.of())).isEqualTo("template-birthday.ftl");
    }

    /**
     * 验证渲染前拒绝未知模板。
     */
    @Test
    void shouldRejectUnknownTemplateBeforeRendering() {
        TemplateManager manager = new TemplateManager((templatePath, data) -> {
            throw new AssertionError("Unknown template must not reach renderer");
        }, List.of(id -> null));

        assertThatIllegalArgumentException().isThrownBy(() -> manager.renderById("missing-template", Map.of()))
                .withMessage("Template id not found");
    }
}
