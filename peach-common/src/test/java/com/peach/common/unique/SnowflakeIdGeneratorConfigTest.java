package com.peach.common.unique;

import com.peach.common.unique.impl.SnowflakeUniqueGenerator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 验证雪花编号生成器的配置行为。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/9 18:55
 */
class SnowflakeIdGeneratorConfigTest {

    @AfterEach
    void clearProperties() {
        System.clearProperty(UniqueGeneratorConst.PROPERTY_SNOWFLAKE_WORKER_ID);
        System.clearProperty(UniqueGeneratorConst.PROPERTY_SNOWFLAKE_DATACENTER_ID);
    }

    /**
     * 验证配置中的工作节点编号不可越界。
     */
    @Test
    void shouldRejectOutOfRangeConfiguredWorkerId() {
        System.setProperty(UniqueGeneratorConst.PROPERTY_SNOWFLAKE_WORKER_ID, "32");

        assertThatThrownBy(SnowflakeUniqueGenerator::new)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(UniqueGeneratorConst.PROPERTY_SNOWFLAKE_WORKER_ID);
    }

    /**
     * 验证配置中的数据中心编号不可越界。
     */
    @Test
    void shouldRejectOutOfRangeConfiguredDatacenterId() {
        System.setProperty(UniqueGeneratorConst.PROPERTY_SNOWFLAKE_DATACENTER_ID, "-1");

        assertThatThrownBy(SnowflakeUniqueGenerator::new)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(UniqueGeneratorConst.PROPERTY_SNOWFLAKE_DATACENTER_ID);
    }
}
