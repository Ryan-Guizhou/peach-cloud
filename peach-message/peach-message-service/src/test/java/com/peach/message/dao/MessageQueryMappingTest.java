package com.peach.message.dao;

import com.peach.message.entity.SiteMessageDO;
import com.peach.message.qo.SiteMessageQO;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证消息查询列和批量写入参数不会被列网格拆断。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 19:30
 */
class MessageQueryMappingTest {

    /**
     * 验证站内信的空字符串更新进入赋值 SQL，未传字段不被清空。
     *
     * @throws Exception 映射资源读取或解析失败
     */
    @Test
    void shouldAssignEmptyStringsAndSkipOmittedMessageFields() throws Exception {
        var configuration = new Configuration();
        String resource = "com/peach/message/dao/SiteMessageDao.xml";
        try (var stream = getClass().getClassLoader().getResourceAsStream(resource)) {
            assertThat(stream).isNotNull();
            new XMLMapperBuilder(stream, configuration, resource, configuration.getSqlFragments()).parse();
        }
        var message = new SiteMessageDO();
        message.setId("message");
        message.setSourceCode("");
        message.setContentMessageKey("");
        var sql = configuration.getMappedStatement("com.peach.message.dao.SiteMessageDao.updateById").getBoundSql(message);
        assertThat(sql.getSql()).contains("SOURCE_CODE = ?", "CONTENT_MESSAGE_KEY = ?").doesNotContain("TITLE_MESSAGE_KEY = ?");
        assertThat(sql.getParameterMappings().stream().map(mapping -> mapping.getProperty()).toList())
                .contains("sourceCode", "contentMessageKey", "id").doesNotContain("titleMessageKey");
    }

    /**
     * 验证站内信接收人列别名和批量插入属性保持一致。
     *
     * @throws Exception 映射资源读取或解析失败
     */
    @Test void receiverColumnAndBatchPropertyRemainIntact() throws Exception {
        var configuration = new Configuration();
        String resource = "com/peach/message/dao/SiteMessageDao.xml";
        try (var stream = getClass().getClassLoader().getResourceAsStream(resource)) {
            assertNotNull(stream);
            new XMLMapperBuilder(stream, configuration, resource, configuration.getSqlFragments()).parse();
        }
        var query = configuration.getMappedStatement("com.peach.message.dao.SiteMessageDao.selectByQO")
                .getBoundSql(new SiteMessageQO());
        assertTrue(query.getSql().contains("RECEIVER_ID as receiverId"));
        var batch = configuration.getMappedStatement("com.peach.message.dao.SiteMessageDao.batchInsert")
                .getBoundSql(Map.of("list", List.of(new SiteMessageDO())));
        assertTrue(batch.getSql().contains("RECEIVER_ID,"));
        assertTrue(batch.getParameterMappings().stream()
                .anyMatch(mapping -> mapping.getProperty().endsWith(".receiverId")));
    }
}
