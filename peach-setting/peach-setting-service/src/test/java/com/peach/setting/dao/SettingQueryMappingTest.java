package com.peach.setting.dao;

import com.peach.setting.entity.IpWhitelistDO;
import com.peach.setting.entity.SiteMessageDO;
import com.peach.setting.qo.IpWhitelistQO;
import com.peach.setting.qo.NoticeQO;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

/**
 * 直接解析真实 Mapper 和查询对象，验证动态 SQL 属性契约。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/23 21:40
 */
class SettingQueryMappingTest {
    private static Configuration configuration;

    /**
     * 解析配置服务真实 Mapper，供后续断言检查动态 SQL 属性。
     *
     * @throws Exception 映射资源读取或解析失败
     */
    @BeforeAll static void parseMappers() throws Exception {
        configuration = new Configuration();
        var resources = new PathMatchingResourcePatternResolver().getResources("classpath*:com/peach/setting/dao/*.xml");
        assertTrue(resources.length > 0);
        for (var resource : resources) {
            try (var stream = resource.getInputStream()) {
                new XMLMapperBuilder(stream, configuration, resource.toString(), configuration.getSqlFragments()).parse();
            }
        }
    }

    /**
     * 验证各查询模型能够生成对应分页 SQL，避免运行时引用缺失属性。
     *
     * @return 各 Mapper 查询入口的动态场景
     */
    @TestFactory Stream<DynamicTest> queryObjectsMatchTheirMapperConditions() {
        return configuration.getMappedStatementNames().stream()
                .filter(name -> name.endsWith(".selectByQO"))
                .map(name -> DynamicTest.dynamicTest(name, () -> {
                    var statement = configuration.getMappedStatement(name);
                    var query = statement.getParameterMap().getType().getDeclaredConstructor().newInstance();
                    assertFalse(statement.getBoundSql(query).getSql().isBlank());
                }));
    }

    /**
     * 验证白名单查询保留禁用状态及机构条件，不引用审计属性。
     */
    @Test void whitelistFiltersRetainScopeAndDisabledStatusWithoutAuditFields() {
        var query = new IpWhitelistQO();
        query.setId("entry"); query.setIpAddress("192.0.2.1"); query.setIpDesc("fixture");
        query.setStatus(0); query.setOrgId("org");
        var sql = configuration.getMappedStatement("com.peach.setting.dao.IpWhitelistDao.selectByQO").getBoundSql(query);
        assertEquals(List.of("id", "ipAddress", "ipDesc", "status", "orgId"),
                sql.getParameterMappings().stream().map(mapping -> mapping.getProperty()).toList());
        assertTrue(sql.getSql().contains("STATUS = ?"));
        assertTrue(sql.getSql().contains("ORDER BY MODIFY_TIME DESC, CREATED_TIME DESC"));
    }

    /**
     * 验证实体查询仍支持审计条件，避免分页模型整改破坏内部统计。
     */
    @Test void entityQueriesKeepAuditConditions() {
        var entity = new IpWhitelistDO();
        entity.setCreatedTime("2026-11-23 00:00:00");
        var sql = configuration.getMappedStatement("com.peach.setting.dao.IpWhitelistDao.count").getBoundSql(entity);
        assertTrue(sql.getParameterMappings().stream().anyMatch(mapping -> mapping.getProperty().equals("createdTime")));
    }

    /**
     * 验证公告分页不会丢弃业务筛选或发布机构条件。
     */
    @Test void shouldRetainNoticeFiltersAndOrganizationScope() {
        var query = new NoticeQO();
        query.setOrgId("publisher");
        query.setId("notice");
        query.setNoticeCode("NOTICE_FIXTURE");
        query.setNoticeType("INFO");
        query.setPublishStatus("DRAFT");
        query.setInboxEnabled(0);
        query.setStatus(0);
        var sql = configuration.getMappedStatement("com.peach.setting.dao.NoticeDao.selectByQO")
                .getBoundSql(query);
        assertThat(sql.getParameterMappings().stream().map(mapping -> mapping.getProperty()).toList())
                .containsExactly("orgId", "id", "noticeCode", "noticeType", "publishStatus", "inboxEnabled", "status");
        assertThat(sql.getSql()).contains("COALESCE(IS_DELETE, 0) = 0");
    }

    /**
     * 验证列表别名和批量插入属性与各实体映射一致。
     *
     * @return 相关配置实体的映射场景
     */
    @TestFactory Stream<DynamicTest> organizationColumnsAndBatchPropertiesStayIntact() {
        return Stream.of(
                new String[]{"Language", "LANGUAGE_NAME", "languageName"},
                new String[]{"NoticeReadRecord", "READ_USER_ID", "readUserId"},
                new String[]{"Notice", "TITLE_MESSAGE_KEY", "titleMessageKey"},
                new String[]{"ValueSet", "VALUE_SET_NAME", "valueSetName"},
                new String[]{"ValueSetItem", "ITEM_CODE", "itemCode"},
                new String[]{"SiteMessage", "RECEIVER_ID", "receiverId"})
                .map(fields -> DynamicTest.dynamicTest(fields[0], () -> {
                    String namespace = "com.peach.setting.dao." + fields[0] + "Dao.";
                    var queryStatement = configuration.getMappedStatement(namespace + "selectByQO");
                    var query = queryStatement.getParameterMap().getType().getDeclaredConstructor().newInstance();
                    assertTrue(queryStatement.getBoundSql(query).getSql().contains(fields[1] + " as " + fields[2]));
                    var entityType = configuration.getMappedStatement(namespace + "batchInsert")
                            .getParameterMap().getType();
                    var entity = entityType
                            .getDeclaredConstructor().newInstance();
                    var batch = configuration.getMappedStatement(namespace + "batchInsert")
                            .getBoundSql(Map.of("list", List.of(entity)));
                    assertTrue(batch.getSql().contains(fields[1]));
                    assertTrue(batch.getParameterMappings().stream()
                            .anyMatch(mapping -> mapping.getProperty().endsWith("." + fields[2])));
                }));
    }

    /**
     * 验证站内信更新和撤回均携带可信机构条件。
     */
    @Test void siteMessageMutationsRequireOrganizationScope() {
        var entity = new SiteMessageDO();
        entity.setId("message");
        entity.setOrgId("org");
        entity.setReadFlag(1);
        var update = configuration.getMappedStatement("com.peach.setting.dao.SiteMessageDao.updateById")
                .getBoundSql(entity);
        assertTrue(update.getSql().contains("AND ORG_ID = ?"));
        var revoke = configuration.getMappedStatement("com.peach.setting.dao.SiteMessageDao.revokeBySourceCode")
                .getBoundSql(Map.of("sourceCode", "notice", "orgId", "org"));
        assertTrue(revoke.getSql().contains("AND ORG_ID = ?"));
        assertEquals(List.of("sourceCode", "orgId"),
                revoke.getParameterMappings().stream().map(mapping -> mapping.getProperty()).toList());
    }
}
