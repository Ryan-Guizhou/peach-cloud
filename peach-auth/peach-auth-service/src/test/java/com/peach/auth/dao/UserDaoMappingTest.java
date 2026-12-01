package com.peach.auth.dao;

import com.peach.auth.vo.UserVO;
import com.peach.auth.qo.UserQO;
import com.peach.satoken.context.UserContext;
import org.junit.jupiter.api.Test;

import java.util.Map;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证 MyBatis 注册的用户查询结果类型符合 PeachDao 的用户视图契约。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 13:45
 */
class UserDaoMappingTest {

    @Test
    void memberDirectoryReadsOnlyWorkContactsOnTheSameRolePath() throws Exception {
        var configuration = new Configuration();
        String resource = "com/peach/auth/dao/UserDao.xml";
        try (var input = Resources.getResourceAsStream(resource)) {
            new XMLMapperBuilder(input, configuration, resource, configuration.getSqlFragments()).parse();
        }

        UserContext actor = new UserContext();
        actor.setUserId("actor");
        actor.setTenantId("tenant");
        actor.setOrgId("organization");
        var statement = configuration.getMappedStatement(UserDao.class.getName() + ".selectScopedByQO");
        String sql = statement.getBoundSql(Map.of("query", new UserQO(), "actor", actor,
                "operation", "LIST", "resourceCode", "POST:/api/auth/user/pageList")).getSql();

        assertThat(sql).contains("FROM PEACH_TENANT_MEMBER tmv", "tmv.MOBILE_PHONE", "tmv.EMAIL",
                "ds.ROLE_ID = r.ROLE_ID", "fa.ROLE_ID = r.ROLE_ID", "fd.RESOURCE_TYPE = 'FIELD'",
                "target_org.ORG_ID = ?", "a.RESOURCE_CODE = ?");
        assertThat(sql).doesNotContain("tu.MOBILE_PHONE", "tu.EMAIL", "tu.PASSWORD", "tu.IDENTITY_CODE", "tu.DEFAULT_ORG_ID");
    }

    /**
     * 解析打包后的 Mapper，让 MyBatis 自己解析结果类型。
     *
     * @param statementId PeachDao 查询语句标识
     * @throws Exception Mapper 资源不可读取时抛出
     */
    @ParameterizedTest
    @ValueSource(strings = {"selectById", "selectByIds", "select"})
    void shouldRegisterUserViewAsTheQueryResultType(String statementId) throws Exception {
        var configuration = new Configuration();
        String resource = "com/peach/auth/dao/UserDao.xml";
        try (var input = Resources.getResourceAsStream(resource)) {
            new XMLMapperBuilder(input, configuration, resource, configuration.getSqlFragments()).parse();
        }

        var statement = configuration.getMappedStatement(UserDao.class.getName() + "." + statementId);

        assertThat(statement.getResultMaps()).singleElement()
                .satisfies(resultMap -> assertThat(resultMap.getType()).isEqualTo(UserVO.class));
    }
}
