package com.peach.database;

import com.zaxxer.hikari.HikariDataSource;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Set;

/**
 * 串行校验与迁移共享 MySQL；连接持有命名锁到整个启动迁移完成，防止并发首次接管竞态。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 22:00
 */
public final class PeachMigrationStrategy implements FlywayMigrationStrategy {
    // 失败向上传播并阻止应用启动；不记录连接凭据，也不尝试 clean/repair。
    @Override
    public void migrate(Flyway flyway) {
        if (flyway.getConfiguration().getDataSource() instanceof HikariDataSource pool
                && pool.getMaximumPoolSize() > 0 && pool.getMaximumPoolSize() < 3) {
            throw new FlywayException("Peach startup migration requires a Hikari maximum pool size of at least 3");
        }
        try (Connection connection = flyway.getConfiguration().getDataSource().getConnection()) {
            String schema = connection.getCatalog();
            if (schema == null || schema.isBlank()) {
                throw new FlywayException("A selected Peach database is required");
            }
            String lockName = lockName(schema);
            boolean locked = false;
            try {
                try (var statement = connection.prepareStatement("SELECT GET_LOCK(?,120)")) {
                    statement.setString(1,lockName);
                    try (var result = statement.executeQuery()) {
                        locked = result.next() && result.getInt(1) == 1;
                    }
                }
                if (!locked) {
                    throw new FlywayException("Timed out waiting for Peach database migration lock");
                }
                validateExistingSchema(connection, schema);
                flyway.migrate();
            } finally {
                if (locked) {
                    try (var statement = connection.prepareStatement("SELECT RELEASE_LOCK(?)")) {
                        statement.setString(1, lockName);
                        statement.execute();
                    }
                }
            }
        } catch (SQLException ex) {
            // JDBC exceptions may contain URLs or SQL values; keep only a safe category.
            throw new FlywayException("Peach database migration connection/lock failed, SQL state=" + ex.getSQLState());
        }
    }
    /**
     * 迁移前检查已有表结构。
     *
     * @param connection 当前连接
     * @param schema 数据库模式
     */
    private static void validateExistingSchema(Connection connection, String schema) throws SQLException {
        Set<String> tables = new HashSet<>();
        try (var statement = connection.prepareStatement("SELECT UPPER(TABLE_NAME) FROM information_schema.TABLES WHERE TABLE_SCHEMA=?")) {
            statement.setString(1,schema);
            try (var result = statement.executeQuery()) {
                while (result.next()) {
                    tables.add(result.getString(1));
                }
            }
        }
        if (tables.isEmpty()) {
            return;
        }
        if (tables.contains("PEACH_FLYWAY_HISTORY")) {
            try(var statement=connection.createStatement();var rows=statement.executeQuery("SELECT "
                    + "COUNT(CASE WHEN TYPE='BASELINE' THEN 1 END), "
                    + "COUNT(CASE WHEN SUCCESS=1 AND VERSION='1' AND TYPE='JDBC' THEN 1 END), "
                    + "COUNT(CASE WHEN SUCCESS=1 AND VERSION IS NOT NULL THEN 1 END) "
                    + "FROM PEACH_FLYWAY_HISTORY")) {
                rows.next();
                if(rows.getInt(1)>0 || (rows.getInt(3)>0 && rows.getInt(2)==0)) {
                    throw new FlywayException("Legacy development migration history is incompatible with the consolidated first version; use a new schema");
                }
            }
            return;
        }
        throw new FlywayException("Initial database version requires an empty schema; existing development databases must use a new schema");
    }
    /**
     * 将库名转换为长度受限、跨实例一致的 MySQL 迁移锁名称。
     */
    private static String lockName(String schema) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(schema.getBytes(StandardCharsets.UTF_8));
            return "peach-migrate:" + HexFormat.of().formatHex(digest).substring(0, 48);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
