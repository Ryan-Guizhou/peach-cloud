package com.peach.auth.dao;

import com.peach.auth.vo.UserVO;
import org.junit.jupiter.api.Test;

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

    /**
     * 验证常规用户查询投影不读取密码凭证及联系方式登录索引。
     * @throws Exception Mapper资源无法加载或解析时测试失败
     */
    @Test
    void shouldNeverLoadPasswordOrLoginIndexesThroughTheGeneralUserProjection() throws Exception {
        var configuration = new Configuration();
        String resource = "com/peach/auth/dao/UserDao.xml";
        try (var input = Resources.getResourceAsStream(resource)) {
            new XMLMapperBuilder(input, configuration, resource, configuration.getSqlFragments()).parse();
        }

        var statement = configuration.getMappedStatement(UserDao.class.getName() + ".selectById");
        String sql = statement.getBoundSql("account-fixture").getSql();

        assertThat(sql).contains("USER_ID as userId", "USER_CODE as userCode", "WHERE USER_ID = ?");
        assertThat(sql).doesNotContain("PASSWORD as password", "EMAIL_LOGIN_HASH", "MOBILE_LOGIN_HASH");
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
