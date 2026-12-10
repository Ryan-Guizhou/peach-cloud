package com.peach.rocket.quickstart.dao;

import com.peach.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 隔离演示订单和事务回查账本的 JDBC 持久化，事务由业务示例入口管理。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10
 */
@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "peach.rocket.jdbc.enabled", havingValue = "true")
public class OrderDemoDao {

    private final JdbcTemplate jdbcTemplate;

    /**
     * 写入演示订单；业务冲突明确失败。
     *
     * @param orderId 订单标识
     * @param amount 金额
     */
    public void insertOrder(Long orderId, BigDecimal amount) {
        try {
            jdbcTemplate.update("INSERT INTO PEACH_QUICKSTART_ORDER "
                            + "(ORDER_ID, AMOUNT, CREATED_TIME, CREATOR_ID) VALUES (?, ?, ?, ?)",
                    orderId, amount, LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                    "quickstart");
        } catch (DuplicateKeyException ex) {
            throw new BusinessException("Quickstart order already exists");
        }
    }

    /**
     * 与订单写入共享当前数据源事务。
     *
     * @param transactionKey 稳定事务标识
     * @param orderId 订单标识
     */
    public void insertTransaction(String transactionKey, Long orderId) {
        try {
            jdbcTemplate.update("INSERT INTO PEACH_QUICKSTART_TX "
                            + "(TX_KEY, ORDER_ID, CREATED_TIME, CREATOR_ID) VALUES (?, ?, ?, ?)",
                    transactionKey, orderId,
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")), "quickstart");
        } catch (DuplicateKeyException ex) {
            throw new BusinessException("Quickstart transaction already exists");
        }
    }

    /**
     * 回查持久化账本，不能以线程内标志替代。
     *
     * @param transactionKey 稳定事务标识
     * @param orderId 订单标识
     * @return 同一事务与订单是否已提交
     */
    public boolean isCommitted(String transactionKey, Long orderId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM PEACH_QUICKSTART_TX WHERE TX_KEY = ? AND ORDER_ID = ? AND IS_DELETE = 0",
                Integer.class, transactionKey, orderId);
        return count != null && count > 0;
    }
}
