package com.peach.monitor.service.impl;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Map;

/**
 * 读取实例状态及当前库的表统计，保留有权读取的部分。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/25 00:00
 */
final class MysqlMetrics {

    /**
     * 查询 MySQL 运行状态的语句。
     */
    private static final String STATUS = """
            SHOW GLOBAL STATUS WHERE Variable_name IN ('Threads_connected','Threads_running','Queries',
              'Com_commit','Com_rollback','Innodb_buffer_pool_reads','Innodb_buffer_pool_read_requests',
              'Bytes_sent','Bytes_received','Slow_queries','Uptime','Connections','Aborted_connects')
            """;
    /**
     * 统计 MySQL 表信息的语句。
     */
    private static final String TABLES = """
            SELECT TABLE_NAME, TABLE_ROWS, DATA_LENGTH, INDEX_LENGTH
              FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_TYPE = 'BASE TABLE'
             ORDER BY DATA_LENGTH + INDEX_LENGTH DESC
            """;

    private MysqlMetrics() {
    }

    /**
     * 采集 MySQL 状态与表统计。
     *
     * @param connection 当前连接
     * @param info 运行信息
     */
    static void collect(Connection connection, Map<String, Object> info) throws SQLException {
        try (Statement query = connection.createStatement()) {
            query.setQueryTimeout(3);
            try (var rows = query.executeQuery(STATUS)) {
                while (rows.next()) {
                    info.put(rows.getString(1), rows.getString(2));
                }
            } catch (SQLException unavailable) {
                info.put("status", "partial");
            }
            try (var rows = query.executeQuery("SELECT @@max_connections, @@character_set_database, @@time_zone")) {
                if (rows.next()) {
                    info.put("max", rows.getInt(1));
                    info.put("charset", rows.getString(2));
                    info.put("zone", rows.getString(3));
                }
            } catch (SQLException unavailable) {
                info.put("status", "partial");
            }
            try (var rows = query.executeQuery(TABLES)) {
                var tables = new ArrayList<Map<String, Object>>();
                long total = 0;
                long indexes = 0;
                int count = 0;
                while (rows.next()) {
                    long data = rows.getLong(3);
                    long index = rows.getLong(4);
                    total += data + index;
                    indexes += index;
                    if (++count <= 10) {
                        tables.add(Map.of("name", rows.getString(1), "rows", rows.getLong(2),
                                "data", data, "index", index, "size", data + index));
                    }
                }
                info.put("tables", tables);
                info.put("size", total);
                info.put("indexes", indexes);
                info.put("tableCount", count);
            } catch (SQLException unavailable) {
                info.put("status", "partial");
            }
        }
    }
}
