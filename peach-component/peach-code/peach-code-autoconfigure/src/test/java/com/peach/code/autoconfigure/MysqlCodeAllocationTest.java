package com.peach.code.autoconfigure;

import com.peach.code.CodeGeneratorException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 使用真实 JDBC 事务验证配置变更、账本、回滚与并发；生产 InnoDB 另有容器测试。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/23 11:00
 */
class MysqlCodeAllocationTest {

    private JdbcTemplate jdbc;
    private DataSourceTransactionManager manager;
    private PeachCodeGenerator generator;

    /**
     * 准备编码规则与数据库流水水位。
     */
    @BeforeEach
    void setup() {
        var dataSource = new DriverManagerDataSource("jdbc:h2:mem:" + UUID.randomUUID()
                + ";MODE=MySQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000", "sa", "");
        jdbc = new JdbcTemplate(dataSource);
        manager = new DataSourceTransactionManager(dataSource);
        generator = new PeachCodeGenerator(jdbc, new CodeProperties(), manager);
        jdbc.execute("CREATE TABLE PEACH_CODE_RULE (CODE_TYPE VARCHAR(32),"
                + "CODE_PREFIX VARCHAR(32),MAX_CODE_WIDTH INT,CURRENT_VALUE BIGINT,STATUS VARCHAR(16),"
                + "MODIFY_TIME VARCHAR(23),PRIMARY KEY(CODE_TYPE))");
        jdbc.execute("CREATE TABLE PEACH_CODE_ISSUED(CODE_TYPE VARCHAR(32),"
                + "CODE_VALUE VARCHAR(64),SEQUENCE_VALUE BIGINT,CREATED_TIME VARCHAR(23),PRIMARY KEY(CODE_VALUE))");
        jdbc.update("INSERT INTO PEACH_CODE_RULE VALUES('MENU','M',5,0,'ENABLE',NULL)");
    }

    /**
     * 验证规则热变更不重置已用序列。
     */
    @Test
    void directRuleEditsApplyWithoutRestartAndDoNotResetSequence() {
        assertThat(generator.next("menu")).isEqualTo("M00001");
        jdbc.update("UPDATE PEACH_CODE_RULE SET CODE_PREFIX='NAV',MAX_CODE_WIDTH=3,CURRENT_VALUE=0");
        assertThat(generator.next("MENU")).isEqualTo("NAV002");
        jdbc.update("UPDATE PEACH_CODE_RULE SET CODE_PREFIX='M',MAX_CODE_WIDTH=5,CURRENT_VALUE=0");
        assertThat(generator.next("MENU")).isEqualTo("M00003");
        assertThat(jdbc.queryForList("SELECT CODE_VALUE FROM PEACH_CODE_ISSUED", String.class))
                .containsExactlyInAnyOrder("M00001", "NAV002", "M00003");
    }

    /**
     * 验证与历史编码冲突时回滚水位。
     */
    @Test
    void collisionWithHistoricalFormatFailsAndRollsBackWatermark() {
        assertThat(generator.next("MENU")).isEqualTo("M00001");
        jdbc.update("UPDATE PEACH_CODE_RULE SET CODE_PREFIX='M0000',MAX_CODE_WIDTH=1");
        // Seed an older code whose rendered form collides after prefix/width editing.
        jdbc.update("INSERT INTO PEACH_CODE_ISSUED VALUES('ROLE','M00002',1,NULL)");
        assertThatThrownBy(() -> generator.next("MENU")).isInstanceOf(CodeGeneratorException.class);
        assertThat(jdbc.queryForObject("SELECT CURRENT_VALUE FROM PEACH_CODE_RULE", Long.class)).isEqualTo(1L);
    }

    /**
     * 验证超出位宽时不预留流水号。
     */
    @Test
    void overflowRejectsWithoutReservingAnything() {
        jdbc.update("UPDATE PEACH_CODE_RULE SET MAX_CODE_WIDTH=1,CURRENT_VALUE=9");
        assertThatThrownBy(() -> generator.next("MENU"))
                .isInstanceOf(CodeGeneratorException.class).hasMessageContaining("MAX_CODE_WIDTH");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_CODE_ISSUED", Long.class)).isZero();
    }

    /**
     * 验证业务回滚不回收已提交的编号。
     */
    @Test
    void businessRollbackDoesNotRecycleCommittedAllocation() {
        new TransactionTemplate(manager).executeWithoutResult(transaction -> {
            assertThat(generator.next("MENU")).isEqualTo("M00001");
            transaction.setRollbackOnly();
        });
        assertThat(generator.next("MENU")).isEqualTo("M00002");
    }

    /**
     * 验证持久化领先的 Redis 水位以避免丢失后重号。
     */
    @Test
    void redisAheadValueMustBeCommittedAndLossCannotRecycleIt() {
        var coordinated = new PeachCodeGenerator(jdbc, new CodeProperties(), manager,
                (type, durable, max) -> 42L);
        assertThat(coordinated.next("MENU")).isEqualTo("M00042");
        assertThat(generator.next("MENU")).isEqualTo("M00043");
        jdbc.update("UPDATE PEACH_CODE_RULE SET CURRENT_VALUE=0");
        assertThat(generator.next("MENU")).isEqualTo("M00044");
    }

    /**
     * 验证 Redis 故障期间仍以持久水位分配并恢复。
     */
    @Test
    void redisFailureKeepsUsingTheSameDurableAllocatorAndRecoversFromItsWatermark() {
        var redis = mock(StringRedisTemplate.class);
        when(redis.execute(any(RedisScript.class), anyList(), any(Object[].class)))
                .thenThrow(new DataAccessResourceFailureException("Injected Redis outage"));
        var coordinated = new PeachCodeGenerator(jdbc, new CodeProperties(), manager,
                new RedisCodeSequenceCoordinator(redis, new CodeProperties()));
        assertThat(coordinated.next("MENU")).isEqualTo("M00001");
        assertThat(generator.next("MENU")).isEqualTo("M00002");
        when(redis.execute(any(RedisScript.class), anyList(), any(Object[].class))).thenReturn("3");
        assertThat(coordinated.next("MENU")).isEqualTo("M00003");
    }

    /**
     * 验证数据库失败后回滚账本且跳过已预留号码。
     */
    @Test
    void databaseFailureAfterRedisReservationRollsBackLedgerAndRecoverySkipsReservation() {
        jdbc.execute("ALTER TABLE PEACH_CODE_RULE ADD CONSTRAINT BLOCK_ALLOCATION CHECK(CURRENT_VALUE=0)");
        var coordinated = new PeachCodeGenerator(jdbc, new CodeProperties(), manager,
                (type, durable, max) -> 42L);
        assertThatThrownBy(() -> coordinated.next("MENU")).isInstanceOf(CodeGeneratorException.class);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_CODE_ISSUED", Long.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT CURRENT_VALUE FROM PEACH_CODE_RULE", Long.class)).isZero();
        jdbc.execute("ALTER TABLE PEACH_CODE_RULE DROP CONSTRAINT BLOCK_ALLOCATION");
        var recovered = new PeachCodeGenerator(jdbc, new CodeProperties(), manager,
                (type, durable, max) -> 43L);
        assertThat(recovered.next("MENU")).isEqualTo("M00043");
        assertThat(generator.next("MENU")).isEqualTo("M00044");
    }

    /**
     * 验证停用、缺失或非法规则均拒绝分配。
     */
    @Test
    void disabledMissingAndInvalidRulesFailClosed() {
        jdbc.update("UPDATE PEACH_CODE_RULE SET STATUS='DISABLE'");
        assertThatThrownBy(() -> generator.next("MENU")).isInstanceOf(CodeGeneratorException.class);
        assertThatThrownBy(() -> generator.next("ROLE")).isInstanceOf(CodeGeneratorException.class);
        assertThatThrownBy(() -> generator.next("MENU_X")).hasMessageContaining("codeType");
        jdbc.update("UPDATE PEACH_CODE_RULE SET STATUS='ENABLE',CODE_PREFIX='bad_prefix'");
        assertThatThrownBy(() -> generator.next("MENU")).hasMessageContaining("CODE_PREFIX");
    }

    /**
     * 验证十八位流水号无精度损失。
     */
    @Test
    void eighteenDigitNumbersRemainExact() {
        jdbc.update("UPDATE PEACH_CODE_RULE SET MAX_CODE_WIDTH=18,CURRENT_VALUE=999999999999999998");
        assertThat(generator.next("MENU")).isEqualTo("M999999999999999999");
        assertThatThrownBy(() -> generator.next("MENU")).hasMessageContaining("MAX_CODE_WIDTH");
    }

    /**
     * 验证双实例按类型串行分配。
     */
    @Test
    void twoInstancesSerializeAllocationsForTheSameType() throws Exception {
        var other = new PeachCodeGenerator(jdbc, new CodeProperties(), manager);
        var start = new CountDownLatch(1);
        List<Future<String>> pending = new ArrayList<>();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 32; i++) {
                var instance = i % 2 == 0 ? generator : other;
                pending.add(executor.submit(() -> {
                    if (!start.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Start timeout");
                    }
                    return instance.next("MENU");
                }));
            }
            start.countDown();
            List<String> codes = new ArrayList<>();
            for (var future : pending) {
                codes.add(future.get(15, TimeUnit.SECONDS));
            }
            assertThat(new HashSet<>(codes)).hasSize(32);
        }
        assertThat(generator.next("MENU")).isEqualTo("M00033");
    }
}
