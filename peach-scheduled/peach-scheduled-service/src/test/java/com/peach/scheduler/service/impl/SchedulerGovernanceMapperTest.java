package com.peach.scheduler.service.impl;

import com.peach.scheduled.qo.SchedulerExecutionQO;
import com.peach.scheduled.qo.SchedulerHandlerQO;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证筛选 SQL 的 MyBatis 绑定边界。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/21 21:50
 */
class SchedulerGovernanceMapperTest {
    /**
     * 验证处理器筛选条件可选且使用绑定参数。
     */
    @Test
    void handlerFiltersShouldBeOptionalAndBound() throws Exception {
        var configuration = load("SchedulerHandlerDao");
        var statement = configuration.getMappedStatement("com.peach.scheduler.dao.SchedulerHandlerDao.selectFiltered");
        var query = new SchedulerHandlerQO();
        assertThat(statement.getBoundSql(query).getSql()).doesNotContain("STATUS =");
        query.setApplicationName("peach-auth");
        query.setStatus("OFFLINE");
        query.setKeyword("' OR 1=1 --");
        var sql = statement.getBoundSql(query);
        assertThat(sql.getSql()).doesNotContain(query.getKeyword()).doesNotContain("ENABLED");
        assertThat(sql.getParameterMappings()).extracting(mapping -> mapping.getProperty())
                .contains("applicationName", "status", "keyword");
    }

    /**
     * 加载调度映射供参数核验。
     *
     * @param name 配置名称
     * @return 映射配置
     */
    private Configuration load(String name) throws Exception {
        Configuration configuration = new Configuration();
        String resource = "com/peach/scheduler/dao/" + name + ".xml";
        try (var stream = getClass().getClassLoader().getResourceAsStream(resource)) {
            new XMLMapperBuilder(stream, configuration, resource, configuration.getSqlFragments()).parse();
        }
        return configuration;
    }

    /**
     * 验证执行查询绑定解析后的时间及其他筛选值。
     */
    @Test
    void executionFiltersShouldBindValuesIncludingParsedDates() throws Exception {
        var configuration = load("SchedulerExecutionDao");
        SchedulerExecutionQO query = new SchedulerExecutionQO();
        query.setExecutionId("' OR 1=1 --");
        query.setTriggerType("MANUAL");
        query.setExecutorInstance("worker");
        query.setScheduledFrom("2026-11-21T00:00:00");
        query.setScheduledTo("2026-11-22T00:00:00");
        var sql = configuration.getMappedStatement("com.peach.scheduler.dao.SchedulerExecutionDao.selectPage")
                .getBoundSql(query);
        assertThat(sql.getSql()).doesNotContain(query.getExecutionId());
        assertThat(sql.getParameterMappings()).extracting(mapping -> mapping.getProperty())
                .contains("executionId", "triggerType", "executorInstance", "scheduledFromValue", "scheduledToValue");
    }
}
