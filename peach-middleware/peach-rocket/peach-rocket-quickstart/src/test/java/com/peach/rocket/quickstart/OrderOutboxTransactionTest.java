package com.peach.rocket.quickstart;

import com.peach.rocket.core.MqSendOptions;
import com.peach.rocket.outbox.MqOutboxPublisher;
import com.peach.rocket.quickstart.dao.OrderDemoDao;
import com.peach.rocket.quickstart.event.OrderCreatedEvent;
import com.peach.rocket.quickstart.example.OrderOutboxExample;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 用真实 JDBC 事务守住 Outbox 写入失败回滚业务记录；不将 Mock 断言当作 Broker 投递证明。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10 00:00
 */
class OrderOutboxTransactionTest {

    /**
     * 验证待发事件写入失败时回滚订单。
     */
    @Test
    void shouldRollBackOrderWhenOutboxWriteFails() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(Scenario.class)) {
            JdbcTemplate jdbc = context.getBean(JdbcTemplate.class);
            try {
                jdbc.execute("CREATE TABLE PEACH_QUICKSTART_ORDER (ORDER_ID BIGINT PRIMARY KEY, "
                        + "AMOUNT DECIMAL(18,2), CREATED_TIME VARCHAR(20), CREATOR_ID VARCHAR(32))");
                MqOutboxPublisher outbox = context.getBean(MqOutboxPublisher.class);
                when(outbox.publish(any(OrderCreatedEvent.class), any(MqSendOptions.class)))
                        .thenThrow(new IllegalStateException("Outbox storage unavailable"));
                OrderCreatedEvent event = new OrderCreatedEvent(1L, BigDecimal.TEN,
                        LocalDateTime.of(2026, 12, 10, 0, 0));

                assertThatIllegalStateException().isThrownBy(() -> context.getBean(OrderOutboxExample.class)
                        .createOrder(event));
                assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM PEACH_QUICKSTART_ORDER", Integer.class))
                        .isZero();
            } finally {
                jdbc.execute("SHUTDOWN");
            }
        }
    }

    /**
     * 仅装配本场景需要的数据源、事务与被测服务。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/10 00:00
     */
    @TestConfiguration(proxyBeanMethods = false)
    @EnableTransactionManagement(proxyTargetClass = true)
    static class Scenario {

        @Bean
        DataSource dataSource() {
            return new DriverManagerDataSource("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "sa", "");
        }

        @Bean
        JdbcTemplate jdbcTemplate(DataSource dataSource) {
            return new JdbcTemplate(dataSource);
        }

        @Bean
        PlatformTransactionManager transactionManager(DataSource dataSource) {
            return new DataSourceTransactionManager(dataSource);
        }

        @Bean
        OrderDemoDao orderDao(JdbcTemplate jdbcTemplate) {
            return new OrderDemoDao(jdbcTemplate);
        }

        @Bean
        MqOutboxPublisher outboxPublisher() {
            return mock(MqOutboxPublisher.class);
        }

        @Bean
        OrderOutboxExample orderOutboxExample(OrderDemoDao orderDao, MqOutboxPublisher publisher) {
            return new OrderOutboxExample(orderDao, publisher);
        }
    }
}
