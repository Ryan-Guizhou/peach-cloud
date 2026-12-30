package com.peach.setting.launch;

import com.peach.database.PeachDatabaseAutoConfiguration;
import com.peach.database.PeachMigrationStrategy;
import com.peach.setting.dao.NoticePublicationDao;
import com.peach.setting.dao.NoticeReadRecordDao;
import com.peach.setting.common.constant.LoginOptionCodes;
import com.peach.setting.dao.QuickCodeDao;
import com.peach.setting.entity.NoticeReadRecordDO;
import com.peach.setting.entity.QuickCodeDO;
import com.peach.setting.qo.NoticeReadRecordQO;
import com.peach.setting.qo.QuickCodeQO;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 在独立MySQL库守住快码真实SQL、可空字段更新和管理员公告发布授权，不使用现有业务库写入测试数据。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/13 13:05
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@EnabledIfEnvironmentVariable(named = "PEACH_FLYWAY_JDBC_URL", matches = ".+")
class PlatformSettingsDatabaseTest {
    private DriverManagerDataSource root;
    private HikariDataSource source;
    private String schema;
    private QuickCodeDao parameters;
    private NoticePublicationDao publications;
    private NoticeReadRecordDao noticeReads;

    /**
     * 初始化本测试独占的当前V1数据库，并装配实际Mapper XML；失败不触碰环境提供的源库。
     */
    @BeforeAll
    void initializeDatabase() throws Exception {
        String url = System.getenv("PEACH_FLYWAY_JDBC_URL");
        String username = System.getenv("PEACH_FLYWAY_USERNAME");
        String password = System.getenv("PEACH_FLYWAY_PASSWORD");
        root = new DriverManagerDataSource(url, username, password);
        schema = "peach_settings_test_" + UUID.randomUUID().toString().replace("-", "");
        new JdbcTemplate(root).execute("CREATE DATABASE `" + schema + "` CHARACTER SET utf8mb4");
        String suffix = url.contains("?") ? url.substring(url.indexOf('?')) : "";
        String prefix = url.substring(0, url.indexOf('/', "jdbc:mysql://".length()) + 1);
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(prefix + schema + suffix);
        config.setUsername(username);
        config.setPassword(password);
        config.setMaximumPoolSize(3);
        source = new HikariDataSource(config);
        new PeachMigrationStrategy().migrate(PeachDatabaseAutoConfiguration.configure(Flyway.configure().dataSource(source)).load());
        SqlSessionFactoryBean factory = new SqlSessionFactoryBean();
        factory.setDataSource(source);
        factory.setConfigLocation(new ClassPathResource("mybatis-config.xml"));
        factory.setMapperLocations(new ClassPathResource("com/peach/setting/dao/QuickCodeDao.xml"),
                new ClassPathResource("com/peach/setting/dao/NoticePublicationDao.xml"),
                new ClassPathResource("com/peach/setting/dao/NotcieReadRecordDao.xml"));
        SqlSessionTemplate session = new SqlSessionTemplate(factory.getObject());
        parameters = session.getMapper(QuickCodeDao.class);
        publications = session.getMapper(NoticePublicationDao.class);
        noticeReads = session.getMapper(NoticeReadRecordDao.class);
    }

    /**
     * 仅释放本类创建的连接池和随机命名测试库，保留环境指定的原库。
     */
    @AfterAll
    void releaseDatabase() {
        if (source != null) {
            source.close();
        }
        if (schema != null && root != null) {
            if (!schema.matches("peach_settings_test_[a-f0-9]{32}")) {
                throw new IllegalStateException("Unsafe settings fixture schema");
            }
            new JdbcTemplate(root).execute("DROP DATABASE `" + schema + "`");
        }
    }

    /**
     * 登录策略只能通过专用更新语句生效，授权绑定同时约束机构和身份。
     */
    @Test
    void loginPolicyUsesDedicatedWritesAndAdministratorMembership() {
        var jdbc = new JdbcTemplate(source);
        String user = jdbc.queryForObject("SELECT USER_ID FROM PEACH_USER WHERE USER_CODE='admin'", String.class);
        String org = jdbc.queryForObject("SELECT ORG_ID FROM PEACH_ORGANIZATION WHERE ORG_CODE='DEFAULT'", String.class);
        assertThat(parameters.isAdministrator(user, org)).isTrue();
        assertThat(parameters.isAdministrator(user, "missing")).isFalse();
        assertThat(parameters.isAdministrator("missing", org)).isFalse();
        assertThat(parameters.lockOptions(LoginOptionCodes.POLICY_MANAGED))
                .hasSize(LoginOptionCodes.POLICY_MANAGED.size());
        assertThat(parameters.selectPublicOptions(LoginOptionCodes.ALL))
                .hasSize(LoginOptionCodes.ALL.size());
        var type = parameters.selectByCode("AUTH_LOGIN.CAPTCHA_TYPE");
        type.setValue("CLICKWORD");
        assertThat(parameters.updateDefinition(type)).isZero();
        assertThat(parameters.updateLoginOption(type)).isOne();
        assertThat(parameters.selectByCode(type.getCode()).getValue()).isEqualTo("CLICKWORD");
        assertThat(parameters.selectByQO(new QuickCodeQO())).noneMatch(row -> row.getCode().startsWith("AUTH_LOGIN.CAPTCHA_"));
    }

    /**
     * 验证实际 MySQL 能读取包含边界值别名的内置网关策略。
     */
    @Test
    void shouldReadBuiltInPolicyWithMySqlCompatibleAliases() {
        var policy = parameters.selectByCode("GATEWAY_IP_WHITELIST_ENABLED");
        assertThat(policy).isNotNull();
        assertThat(policy.getValue()).isEqualTo("false");
        assertThat(policy.getMaxValue()).isNull();
    }

    /**
     * 验证参数值与上下界可以清空，同时保留默认值定义。
     */
    @Test
    void shouldPersistExplicitlyClearedParameterValuesAndBounds() {
        QuickCodeDO value = new QuickCodeDO();
        value.setId(UUID.randomUUID().toString().replace("-", ""));
        value.setCode("TEST.NULLABLE");
        value.setName("可空参数回归");
        value.setValueType("NUMBER");
        value.setValue("5");
        value.setDefaultValue("4");
        value.setMinValue(BigDecimal.ONE);
        value.setMaxValue(BigDecimal.TEN);
        value.setStatus(1);
        value.setPublicFlag(0);
        value.setIsDelete(0);
        parameters.insert(value);
        value.setValue(null);
        value.setMinValue(null);
        value.setMaxValue(null);
        parameters.updateDefinition(value);
        var stored = parameters.selectById(value.getId());
        assertThat(stored.getValue()).isNull();
        assertThat(stored.getDefaultValue()).isEqualTo("4");
        assertThat(stored.getMinValue()).isNull();
        assertThat(stored.getMaxValue()).isNull();
    }

    @Test
    void shouldExcludeDedicatedGatewayParametersFromGenericManagement() {
        assertThat(parameters.selectByQO(new QuickCodeQO())).noneMatch(value -> value.getCode().startsWith("GATEWAY_"));
        assertThat(parameters.selectByCode("GATEWAY_IP_WHITELIST_ENABLED")).isNotNull();
    }

    @Test
    void shouldFindPublishOrganizationsUsingCurrentAuthorizationStates() {
        String actor = new JdbcTemplate(source).queryForObject("SELECT USER_ID FROM PEACH_USER ORDER BY USER_ID LIMIT 1", String.class);
        assertThat(publications.selectAuthorizedOrganizations(actor)).hasSize(2);
    }

    /**
     * 验证三种删除入口保留历史行，普通读取和更新均排除已删除记录。
     */
    @Test
    void shouldRetainHistoryAndExcludeLogicallyDeletedNoticeReads() {
        for (int mode = 0; mode < 3; mode++) {
            var record = noticeReadFixture();
            noticeReads.insert(record);
            if (mode == 0) {
                noticeReads.delById(record.getId());
            } else if (mode == 1) {
                noticeReads.delByIds(List.of(record.getId()));
            } else {
                noticeReads.del(record);
            }
            assertThat(noticeReads.selectById(record.getId())).isNull();
            assertThat(noticeReads.selectByIds(List.of(record.getId()))).isEmpty();
            assertThat(noticeReads.select(record)).isEmpty();
            assertThat(noticeReads.count(record)).isZero();
            var query = new NoticeReadRecordQO();
            query.setOrgId(record.getOrgId());
            assertThat(noticeReads.selectByQO(query)).isEmpty();
            record.setReadTime("changed-after-delete");
            noticeReads.updateById(record);
            noticeReads.update(record);
            var historical = noticeReads.selectByNoticeCodeAndUserId(
                    record.getOrgId(), record.getNoticeCode(), record.getReadUserId());
            assertThat(historical).isNotNull();
            assertThat(historical.getIsDelete()).isEqualTo(1);
            assertThat(historical.getReadTime()).isEqualTo("2026-12-13 00:00:00");
        }
    }

    /**
     * 验证阅读记录更新允许清空字符串，未传字段仍保留原值。
     */
    @Test
    void shouldPersistEmptyNoticeReadTimeWithoutClearingOmittedFields() {
        var record = noticeReadFixture();
        noticeReads.insert(record);
        var change = new NoticeReadRecordDO();
        change.setId(record.getId());
        change.setReadTime("");
        noticeReads.updateById(change);
        var stored = noticeReads.selectById(record.getId());
        assertThat(stored.getReadTime()).isEmpty();
        assertThat(stored.getReadUserId()).isEqualTo(record.getReadUserId());
        assertThat(stored.getIsDelete()).isZero();
    }

    /**
     * 创建独立机构和业务键的阅读夹具，避免各删除入口互相影响。
     *
     * @return 未删除的阅读记录
     */
    private NoticeReadRecordDO noticeReadFixture() {
        var record = new NoticeReadRecordDO();
        record.setId(UUID.randomUUID().toString().replace("-", ""));
        record.setOrgId(record.getId());
        record.setNoticeCode("TEST_" + record.getId());
        record.setReadUserId("fixture-reader");
        record.setReadTime("2026-12-13 00:00:00");
        return record;
    }
}
