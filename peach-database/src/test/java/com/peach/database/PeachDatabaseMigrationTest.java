package com.peach.database;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.code.CodeGeneratorException;
import com.peach.code.autoconfigure.CodeProperties;
import com.peach.code.autoconfigure.PeachCodeGenerator;
import com.zaxxer.hikari.HikariDataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.MySQLContainer;
import org.yaml.snakeyaml.Yaml;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

/**
 * MySQL 空库、接管、重复启动、并发迁移及失败保护集成验证。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 22:00
 */
class PeachDatabaseMigrationTest {
    static MySQLContainer<?> mysql;
    static String url, username, password;
    /**
     * 迁移测试创建并需要清理的数据库名。
     */
    static final List<String> schemas = new ArrayList<>();
    /**
     * 创建迁移测试数据库。
     */
    @BeforeAll static void database() throws Exception {
        if (System.getenv("PEACH_FLYWAY_JDBC_URL") != null) {
            url = System.getenv("PEACH_FLYWAY_JDBC_URL");
            username = System.getenv("PEACH_FLYWAY_USERNAME");
            password = System.getenv("PEACH_FLYWAY_PASSWORD");
            return;
        }
        if ("true".equals(System.getenv("PEACH_FLYWAY_DB_SMOKE"))) {
            String address=System.getenv().getOrDefault("NACOS_SERVER_ADDR","127.0.0.1:8848");
            String namespace=System.getenv().getOrDefault("NACOS_NAMESPACE","dba0fbb1-fe66-464e-afce-33ba45c43b2b");
            var response=HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create("http://"+address+"/nacos/v2/cs/config?dataId=peach-datasource.yml&group=PEACH-CLOUD&namespaceId="+namespace)).GET().build(),HttpResponse.BodyHandlers.ofString());
            assertEquals(200,response.statusCode());
            var body=new ObjectMapper().readTree(response.body());
            Map<?,?> config=new Yaml().load(body.path("data").asText());
            var db=(Map<?,?>)((Map<?,?>)((Map<?,?>)config.get("spring")).get("datasource")).get("hikari");
            url=db.get("jdbc-url").toString();username=db.get("username").toString();password=db.get("password").toString();
        } else {
            boolean available=DockerClientFactory.instance().isDockerAvailable();
            if ("true".equals(System.getenv("CI"))) {
                assertTrue(available, "Migration CI requires a working Docker daemon");
            }
            Assumptions.assumeTrue(available,"Docker is required unless PEACH_FLYWAY_DB_SMOKE=true");
            mysql=new MySQLContainer<>("mysql:8.0.36");mysql.start();
            url=mysql.getJdbcUrl();username="root";password=mysql.getPassword();
        }
    }
    /**
     * 清理迁移测试创建的数据库。
     */
    @AfterAll static void cleanup() {
        if (url!=null) {
            var jdbc=new JdbcTemplate(new DriverManagerDataSource(url,username,password));
            for(String schema:schemas) {
                if(!schema.matches("peach_[a-f0-9]{32}")) {
                    throw new IllegalStateException("Unsafe fixture schema");
                }
                jdbc.execute("DROP DATABASE `"+schema+"`");
            }
        }
        if(mysql!=null) {
            mysql.stop();
        }
    }
    /**
     * 构造迁移场景所需的数据源。
     *
     * @return 测试数据源
     */
    private DriverManagerDataSource source() {
        String database = "peach_" + UUID.randomUUID().toString().replace("-", "");
        var root = new DriverManagerDataSource(url,username,password);
        new JdbcTemplate(root).execute("CREATE DATABASE `" + database + "` CHARACTER SET utf8mb4 ");
        schemas.add(database);
        String jdbcUrl=url.substring(0,url.indexOf('/',"jdbc:mysql://".length())+1)+database+(url.contains("?")?url.substring(url.indexOf('?')):"");
        return new DriverManagerDataSource(jdbcUrl,username,password);
    }
    private Flyway flyway(DriverManagerDataSource source) { return PeachDatabaseAutoConfiguration.configure(Flyway.configure().dataSource(source)).load(); }
    private void migrate(DriverManagerDataSource source) { new PeachMigrationStrategy().migrate(flyway(source)); }

    /**
     * 各机构管理员必须拥有完整且类型匹配的资源；批量生成主键不得覆盖其他资源行。
     */
    @Test
    void shouldKeepEveryAdministratorGrantAlignedWithItsResourceDefinition() {
        var source = source();
        migrate(source);
        var jdbc = new JdbcTemplate(source);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_ROLE r CROSS JOIN PEACH_RESOURCE d "
                + "JOIN PEACH_FUNCTION f ON f.FUNC_CODE=d.FUNC_CODE "
                + "LEFT JOIN PEACH_AUTH_RESOURCE a ON a.ORG_ID=r.ORG_ID AND a.PARTY_CODE=r.ROLE_CODE "
                + "AND a.FUNC_CODE=d.FUNC_CODE AND a.RESOURCE_CODE=d.RESOURCE_CODE AND a.OP_TYPE=d.RESOURCE_TYPE "
                + "AND COALESCE(a.IS_DELETE,0)=0 WHERE r.ROLE_CODE='RL0001' AND r.ROLE_TYPE='SYSTEM' "
                + "AND COALESCE(r.IS_DELETE,0)=0 AND COALESCE(d.IS_DELETE,0)=0 "
                + "AND COALESCE(f.IS_DELETE,0)=0 AND COALESCE(f.IS_DISABLE,0)=0 AND a.RESOURCE_ID IS NULL", Integer.class)).isZero();
    }
    /**
     * 验证机构维度首版种子完整，已移除的租户管理功能不再出现，并且重启不会覆盖开发数据。
     */
    @Test
    void initializesCompleteFirstVersionAndKeepsRestartChanges() {
        var source=source();migrate(source);var jdbc=new JdbcTemplate(source);
        assertEquals(12,jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_FLYWAY_HISTORY",Integer.class));
        assertEquals("12",jdbc.queryForObject("SELECT VERSION FROM PEACH_FLYWAY_HISTORY ORDER BY INSTALLED_RANK DESC LIMIT 1",String.class));
        assertEquals(33,jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_ROUTER",Integer.class));
        assertEquals(5, jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_RESOURCE WHERE FUNC_CODE='F0034' AND IS_DELETE=0", Integer.class));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_ROUTER WHERE ROUTER_URL='/login-settings' AND FUNC_CODE='F0034'", Integer.class));
        assertEquals(282,jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_RESOURCE WHERE COALESCE(IS_DELETE, 0) = 0",Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_ROUTER WHERE ROUTER_CODE='RT0025'", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_FUNCTION WHERE FUNC_CODE='F0025'", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_RESOURCE WHERE FUNC_CODE='F0025'", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_AUTH_RESOURCE WHERE FUNC_CODE='F0025'", Integer.class));
        assertEquals(4,jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_CODE_RULE WHERE MAX_CODE_WIDTH=4",Integer.class));
        for(String spec:List.of("PEACH_MENU:MENU_CODE:M","PEACH_FUNCTION:FUNC_CODE:F","PEACH_ROUTER:ROUTER_CODE:RT","PEACH_ROLE:ROLE_CODE:RL")) {
            String[] p=spec.split(":");assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM "+p[0]+" WHERE "+p[1]+" NOT REGEXP '^"+p[2]+"[0-9]{4}$'",Integer.class));
        }
        assertEquals(2,jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_AUTH_RESOURCE WHERE RESOURCE_CODE='POST:/api/auth/router/pageList'",Integer.class));
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_MENU m LEFT JOIN PEACH_FUNCTION f ON f.FUNC_CODE=m.FUNC_CODE WHERE m.FUNC_CODE IS NOT NULL AND f.FUNC_ID IS NULL",Integer.class));
        var generator=new PeachCodeGenerator(jdbc,new CodeProperties(),new DataSourceTransactionManager(source));
        for (String type : List.of("MENU", "FUNCTION", "ROUTER", "ROLE")) {
            assertTrue(generator.next(type).matches(Map.of("MENU", "M", "FUNCTION", "F", "ROUTER", "RT", "ROLE", "RL").get(type) + "[0-9]{4}"));
        }
        jdbc.update("UPDATE PEACH_CODE_RULE SET CURRENT_VALUE=9999 WHERE CODE_TYPE='MENU'");assertThrows(CodeGeneratorException.class,()->generator.next("MENU"));
        jdbc.update("UPDATE PEACH_ROLE SET ROLE_NAME='Custom name' WHERE ROLE_CODE='RL0001'");migrate(source);assertEquals(2,jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_ROLE WHERE ROLE_NAME='Custom name'",Integer.class));
    }
    @Test void refusesNonEmptyUnversionedSchemas() {
        var source=source();var jdbc=new JdbcTemplate(source);jdbc.execute("CREATE TABLE PEACH_USER(USER_ID INT)");assertThrows(Exception.class,()->migrate(source));
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA=DATABASE()",Integer.class));
    }
    /**
     * 拒绝旧版迁移历史，不通过跳过首版或删除当前数据继续启动。
     */
    @Test
    void rejectsLegacyHistoryRatherThanSkippingConsolidatedVersion() {
        for(String type:List.of("BASELINE","JDBC")) {
            var source=source();migrate(source);var jdbc=new JdbcTemplate(source);
            jdbc.update("UPDATE PEACH_FLYWAY_HISTORY SET VERSION='14',TYPE=?",type);
            assertThrows(Exception.class,()->migrate(source));
            assertEquals(33,jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_ROUTER",Integer.class));
            assertEquals("14",jdbc.queryForObject("SELECT DISTINCT VERSION FROM PEACH_FLYWAY_HISTORY",String.class));
        }
    }
    /**
     * 验证校验和冲突及 SQL 失败不会触发清库。
     */
    @Test void blocksChecksumAndSqlFailuresWithoutCleaning() {
        var source=source();migrate(source);var jdbc=new JdbcTemplate(source);
        jdbc.update("UPDATE PEACH_FLYWAY_HISTORY SET CHECKSUM=CHECKSUM+1 WHERE VERSION='1'");assertThrows(Exception.class,()->migrate(source));
        jdbc.update("UPDATE PEACH_FLYWAY_HISTORY SET CHECKSUM=CHECKSUM-1 WHERE VERSION='1'");
        var failure=PeachDatabaseAutoConfiguration.configure(Flyway.configure().dataSource(source)).locations("classpath:db/peach/migration","classpath:db/peach/failure").load();
        assertThrows(Exception.class,()->new PeachMigrationStrategy().migrate(failure));assertTrue(jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_ROLE",Integer.class)>0);
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_FLYWAY_HISTORY WHERE SUCCESS=0",Integer.class));
    }
    /**
     * 两个进程同时启动时每个版本只应用一次，命名锁保证不重复执行。
     */
    @Test void concurrentStartsApplyEachVersionOnce() throws Exception {
        var source = source();
        try (var executor = Executors.newFixedThreadPool(2)) {
            var a = executor.submit(() -> migrate(source));
            var b = executor.submit(() -> migrate(source));
            a.get(90, TimeUnit.SECONDS);
            b.get(90, TimeUnit.SECONDS);
        }
        assertEquals(12, new JdbcTemplate(source).queryForObject("SELECT COUNT(*) FROM PEACH_FLYWAY_HISTORY", Integer.class));
        flyway(source).validate();
    }

    /**
     * Boot 启动时自动执行首版迁移，连接池过小时拒绝迁移而不是冒险并行初始化。
     */
    @Test void bootRunsInitialVersionAndRejectsInsufficientPool() {
        var source = source();
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(PeachDatabaseAutoConfiguration.class, FlywayAutoConfiguration.class))
                .withBean(DataSource.class, () -> source)
                .run(context -> assertNull(context.getStartupFailure()));
        try (var pool = new HikariDataSource()) {
            pool.setJdbcUrl(source.getUrl());
            pool.setUsername(username);
            pool.setPassword(password);
            pool.setMaximumPoolSize(1);
            assertThrows(Exception.class, () -> new PeachMigrationStrategy()
                    .migrate(PeachDatabaseAutoConfiguration.configure(Flyway.configure().dataSource(pool)).load()));
        }
    }
}
