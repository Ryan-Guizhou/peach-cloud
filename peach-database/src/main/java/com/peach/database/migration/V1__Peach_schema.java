package com.peach.database.migration;

import org.flywaydb.core.api.FlywayException;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.datasource.init.ScriptUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.List;
import java.util.zip.CRC32;

/**
 * 首版直接创建完整表结构和系统种子，不重放历史升级链。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 22:00
 */
public final class V1__Peach_schema extends BaseJavaMigration {

    /**
     * 首版按建表、种子数据的顺序执行固定资源。
     */
    private static final List<String> RESOURCES = List.of("ALL_TABLE_CREATE.sql", "INIT.sql");

    /**
     * 读取首版资源并统一换行符，使校验和不受 Windows 换行影响；资源缺失时拒绝迁移。
     *
     * @param resource 首版资源文件名
     * @return UTF-8 编码的资源内容
     * @throws IllegalStateException 资源无法读取
     */
    private byte[] source(String resource) {
        try {
            return new ClassPathResource("db/peach/baseline/" + resource)
                    .getContentAsString(StandardCharsets.UTF_8).replace("\r\n", "\n")
                    .getBytes(StandardCharsets.UTF_8);
        } catch (IOException failure) {
            throw new IllegalStateException("Missing initial database resource");
        }
    }

    @Override
    public Integer getChecksum() {
        var crc = new CRC32();
        for (String resource : RESOURCES) {
            crc.update(resource.getBytes(StandardCharsets.UTF_8));
            crc.update(source(resource));
        }
        return (int) crc.getValue();
    }

    @Override
    public boolean canExecuteInTransaction() {
        return false;
    }

    @Override
    public void migrate(Context context) {
        for (String resource : RESOURCES) {
            try {
                ScriptUtils.executeSqlScript(context.getConnection(),
                        new EncodedResource(new ByteArrayResource(source(resource)), StandardCharsets.UTF_8));
            } catch (DataAccessException failure) {
                // SQL 原文可能包含初始化凭据，只报告固定文件名、SQL 状态与厂商错误码。
                Throwable cause = failure.getMostSpecificCause();
                String detail = cause instanceof SQLException sqlFailure
                        ? ", SQL state=" + sqlFailure.getSQLState() + ", vendor code=" + sqlFailure.getErrorCode()
                        : "";
                throw new FlywayException("Initial database script " + resource + " failed" + detail
                        + "; inspect the empty development schema before retry");
            }
        }
    }
}
