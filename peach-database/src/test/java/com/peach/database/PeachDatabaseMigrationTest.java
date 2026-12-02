package com.peach.database;

import com.peach.code.CodeGeneratorException;
import com.peach.code.autoconfigure.CodeProperties;
import com.peach.code.autoconfigure.PeachCodeGenerator;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.DockerClientFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.yaml.snakeyaml.Yaml;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.*;

/**
 * MySQL 空库、接管、重复启动、并发迁移及失败保护集成验证。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 22:00
 */
class PeachDatabaseMigrationTest {
    static MySQLContainer<?> mysql;
    static String url, username, password;
    static final List<String> schemas = new ArrayList<>();
    @BeforeAll static void database() throws Exception {
        if ("true".equals(System.getenv("PEACH_FLYWAY_DB_SMOKE"))) {
            String address=System.getenv().getOrDefault("NACOS_SERVER_ADDR","127.0.0.1:8848");
            String namespace=System.getenv().getOrDefault("NACOS_NAMESPACE","dba0fbb1-fe66-464e-afce-33ba45c43b2b");
            var response=HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create("http://"+address+"/nacos/v1/cs/configs?dataId=peach-datasource.yml&group=PEACH-CLOUD&tenant="+namespace)).GET().build(),HttpResponse.BodyHandlers.ofString());
            assertEquals(200,response.statusCode());
            Map<?,?> config=new Yaml().load(response.body());
            var db=(Map<?,?>)((Map<?,?>)((Map<?,?>)config.get("spring")).get("datasource")).get("hikari");
            url=db.get("jdbc-url").toString();username=db.get("username").toString();password=db.get("password").toString();
        } else {
            boolean available=DockerClientFactory.instance().isDockerAvailable();
            if ("true".equals(System.getenv("CI"))) assertTrue(available,"Migration CI requires a working Docker daemon");
            Assumptions.assumeTrue(available,"Docker is required unless PEACH_FLYWAY_DB_SMOKE=true");
            mysql=new MySQLContainer<>("mysql:8.0.36");mysql.start();
            url=mysql.getJdbcUrl();username="root";password=mysql.getPassword();
        }
    }
    @AfterAll static void cleanup() {
        if (url!=null) {
            var jdbc=new JdbcTemplate(new DriverManagerDataSource(url,username,password));
            for(String schema:schemas) {
                if(!schema.matches("peach_[a-f0-9]{32}")) throw new IllegalStateException("Unsafe fixture schema");
                jdbc.execute("DROP DATABASE `"+schema+"`");
            }
        }
        if(mysql!=null) mysql.stop();
    }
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
     * 验证 SaaS 首版全局目录与平台模板完整初始化，不创建隐式账号、租户或授权；
     * 同时校验独立发号命名空间、序号上限及重启不覆盖业务变更。
     */
    @Test
    void initializesCompleteFirstVersionAndKeepsRestartChanges() {
        var source = source();
        migrate(source);
        var jdbc = new JdbcTemplate(source);
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_FLYWAY_HISTORY", Integer.class));
        assertEquals("1", jdbc.queryForObject("SELECT VERSION FROM PEACH_FLYWAY_HISTORY ORDER BY INSTALLED_RANK DESC LIMIT 1", String.class));
        assertEquals(25, jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_ROUTER", Integer.class));
        assertEquals(308, jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_RESOURCE", Integer.class));
        assertEquals(8, jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_CODE_RULE WHERE MAX_CODE_WIDTH=4", Integer.class));
        assertEquals(4, jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_CODE_RULE WHERE CODE_NAMESPACE='GLOBAL' AND TENANT_ID IS NULL", Integer.class));
        assertEquals(4, jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_CODE_RULE WHERE CODE_NAMESPACE='PLATFORM' AND TENANT_ID IS NULL", Integer.class));
        for (String spec : List.of("PEACH_MENU:MENU_CODE:M", "PEACH_FUNCTION:FUNC_CODE:F", "PEACH_ROUTER:ROUTER_CODE:RT")) {
            String[] p = spec.split(":");
            assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM " + p[0] + " WHERE " + p[1]
                    + " NOT REGEXP '^" + p[2] + "[0-9]{4}$'", Integer.class));
        }
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_ROLE WHERE AUTH_DOMAIN='PLATFORM' "
                + "AND TENANT_ID IS NULL AND ORG_ID IS NULL AND ROLE_KEY IN ('PLATFORM_SUPER_ADMIN','PLATFORM_ADMIN') "
                + "AND ROLE_CODE=ROLE_KEY", Integer.class));
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_ROLE", Integer.class));
        for (String table : List.of("PEACH_TENANT", "PEACH_USER", "PEACH_PLATFORM_MEMBER", "PEACH_TENANT_MEMBER", "PEACH_AUTH_RESOURCE")) {
            assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class));
        }
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_RESOURCE WHERE RESOURCE_CODE='POST:/api/auth/platform/catalog/router/pageList' "
                + "AND RESOURCE_SCOPE='PLATFORM' AND IS_GRANTABLE=0", Integer.class));
        for (String table : List.of("PEACH_MENU", "PEACH_ROUTER", "PEACH_RESOURCE")) {
            assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM " + table + " m LEFT JOIN PEACH_FUNCTION f "
                    + "ON f.FUNC_ID=m.FUNC_ID AND f.FUNC_CODE=m.FUNC_CODE AND f.TENANT_ID IS NULL "
                    + "WHERE m.FUNC_CODE IS NOT NULL AND f.FUNC_ID IS NULL", Integer.class));
        }
        var generator = new PeachCodeGenerator(jdbc, new CodeProperties(), new DataSourceTransactionManager(source));
        for (String namespace : List.of("GLOBAL", "PLATFORM")) {
            for (String type : List.of("MENU", "FUNCTION", "ROUTER", "ROLE")) {
                String prefix = Map.of("MENU", "M", "FUNCTION", "F", "ROUTER", "RT", "ROLE", "RL").get(type);
                assertTrue(generator.next(namespace, type).matches(prefix + "[0-9]{4}"));
            }
        }
        jdbc.update("UPDATE PEACH_CODE_RULE SET CURRENT_VALUE=9999 WHERE CODE_NAMESPACE='GLOBAL' AND CODE_TYPE='MENU'");
        assertThrows(CodeGeneratorException.class, () -> generator.next("GLOBAL", "MENU"));
        assertTrue(generator.next("PLATFORM", "MENU").matches("M[0-9]{4}"));
        jdbc.update("UPDATE PEACH_ROLE SET ROLE_NAME='Custom name'");
        migrate(source);
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_ROLE WHERE ROLE_NAME='Custom name'", Integer.class));
    }
    @Test void refusesNonEmptyUnversionedSchemas() {
        var source=source();var jdbc=new JdbcTemplate(source);jdbc.execute("CREATE TABLE PEACH_USER(USER_ID INT)");assertThrows(Exception.class,()->migrate(source));
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA=DATABASE()",Integer.class));
    }
    /**
     * 验证历史版本记录无法跳过首版迁移，失败后全局目录和历史记录保持原状。
     */
    @Test
    void rejectsLegacyHistoryRatherThanSkippingConsolidatedVersion() {
        for(String type:List.of("BASELINE","JDBC")) {
            var source=source();migrate(source);var jdbc=new JdbcTemplate(source);
            jdbc.update("UPDATE PEACH_FLYWAY_HISTORY SET VERSION='14',TYPE=?",type);
            assertThrows(Exception.class,()->migrate(source));
            assertEquals(25,jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_ROUTER",Integer.class));
            assertEquals("14",jdbc.queryForObject("SELECT DISTINCT VERSION FROM PEACH_FLYWAY_HISTORY",String.class));
        }
    }
    @Test void blocksChecksumAndSqlFailuresWithoutCleaning() {
        var source=source();migrate(source);var jdbc=new JdbcTemplate(source);
        jdbc.update("UPDATE PEACH_FLYWAY_HISTORY SET CHECKSUM=CHECKSUM+1 WHERE VERSION='1'");assertThrows(Exception.class,()->migrate(source));
        jdbc.update("UPDATE PEACH_FLYWAY_HISTORY SET CHECKSUM=CHECKSUM-1 WHERE VERSION='1'");
        var failure=PeachDatabaseAutoConfiguration.configure(Flyway.configure().dataSource(source)).locations("classpath:db/peach/migration","classpath:db/peach/failure").load();
        assertThrows(Exception.class,()->new PeachMigrationStrategy().migrate(failure));assertTrue(jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_ROLE",Integer.class)>0);
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_FLYWAY_HISTORY WHERE SUCCESS=0",Integer.class));
    }
    @Test void concurrentStartsShareSingleVersion() throws Exception {
        var source=source();try(var executor=Executors.newFixedThreadPool(2)) {var a=executor.submit(()->migrate(source));var b=executor.submit(()->migrate(source));a.get(90,TimeUnit.SECONDS);b.get(90,TimeUnit.SECONDS);}
        assertEquals(1,new JdbcTemplate(source).queryForObject("SELECT COUNT(*) FROM PEACH_FLYWAY_HISTORY",Integer.class));flyway(source).validate();
    }
    @Test void bootRunsInitialVersionAndRejectsInsufficientPool() {
        var source=source();new org.springframework.boot.test.context.runner.ApplicationContextRunner().withConfiguration(org.springframework.boot.autoconfigure.AutoConfigurations.of(PeachDatabaseAutoConfiguration.class,org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration.class)).withBean(javax.sql.DataSource.class,()->source).run(context->assertNull(context.getStartupFailure()));
        try(var pool=new com.zaxxer.hikari.HikariDataSource()) {pool.setJdbcUrl(source.getUrl());pool.setUsername(username);pool.setPassword(password);pool.setMaximumPoolSize(1);assertThrows(Exception.class,()->new PeachMigrationStrategy().migrate(PeachDatabaseAutoConfiguration.configure(Flyway.configure().dataSource(pool)).load()));}
    }
}
