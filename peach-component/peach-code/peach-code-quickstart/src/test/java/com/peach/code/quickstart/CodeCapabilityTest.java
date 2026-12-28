package com.peach.code.quickstart;

import com.peach.code.CodeGenerator;
import com.peach.code.CodeGeneratorException;
import com.peach.code.quickstart.example.IsolatedCodeExample;
import com.peach.code.quickstart.example.SequentialCodeExample;
import com.peach.code.quickstart.generator.InMemoryCodeGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 验证公开 {@link CodeGenerator} 的顺序发号、按类型隔离与非法参数拒绝。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 17:55
 */
@SpringBootTest(properties = "quickstart.code.demo.enabled=false")
class CodeCapabilityTest {

    private final SequentialCodeExample sequentialCodeExample;

    private final IsolatedCodeExample isolatedCodeExample;

    private final InMemoryCodeGenerator codeGenerator;

    /**
     * 在同一生成器上对比连续取号和业务维度隔离。
     */
    @Autowired
    CodeCapabilityTest(SequentialCodeExample sequentialCodeExample,
            IsolatedCodeExample isolatedCodeExample,
            InMemoryCodeGenerator codeGenerator) {
        this.sequentialCodeExample = sequentialCodeExample;
        this.isolatedCodeExample = isolatedCodeExample;
        this.codeGenerator = codeGenerator;
    }

    @BeforeEach
    void reset() {
        codeGenerator.reset();
    }

    /**
     * 验证相同类型的编码依次分配。
     */
    @Test
    void shouldAllocateSequentialCodesForTheSameType() {
        String first = sequentialCodeExample.nextMenu();
        String second = sequentialCodeExample.nextMenu();

        assertThat(first).isEqualTo("M00001");
        assertThat(second).isEqualTo("M00002");
    }

    /**
     * 验证不同类型分别维护序列。
     */
    @Test
    void shouldIsolateSequencesByType() {
        String menu = isolatedCodeExample.next("MENU");
        String role = isolatedCodeExample.next("ROLE");

        assertThat(menu).isEqualTo("M00001");
        assertThat(role).isEqualTo("R00001");
    }

    /**
     * 验证非法业务类型被拒绝。
     */
    @Test
    void shouldRejectIllegalType() {
        assertThatThrownBy(() -> isolatedCodeExample.next("MENU*"))
                .isInstanceOf(CodeGeneratorException.class)
                .hasMessageContaining("codeType");
        assertThatThrownBy(() -> isolatedCodeExample.next("MENU_X"))
                .isInstanceOf(CodeGeneratorException.class)
                .hasMessageContaining("codeType");
    }

    @Test
    void resourceAndFunctionUseStableTypesAndDefaultPrefixes() {
        assertThat(isolatedCodeExample.next("RESOURCE")).isEqualTo("RES00001");
        assertThat(isolatedCodeExample.next("FUNCTION")).isEqualTo("F00001");
    }
}
