package com.peach.fileservice.dao;

import com.peach.fileservice.vo.FileUploadSessionVO;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 验证定时清理使用的映射完整，并仅选择到期且未结束的上传会话。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 19:35
 */
class FileUploadSessionMappingTest {

    /**
     * 验证清理查询与会话状态更新的参数映射。
     */
    @Test void cleanupQueriesAndStateUpdatesMatchDaoContract() throws Exception {
        var configuration = new Configuration();
        String resource = "com/peach/fileservice/dao/FileUploadSessionDao.xml";
        try (var stream = getClass().getClassLoader().getResourceAsStream(resource)) {
            assertNotNull(stream);
            new XMLMapperBuilder(stream, configuration, resource, configuration.getSqlFragments()).parse();
        }
        String prefix = "com.peach.fileservice.dao.FileUploadSessionDao.";
        var statement = configuration.getMappedStatement(prefix + "selectExpiredSessions");
        assertEquals(FileUploadSessionVO.class, statement.getResultMaps().getFirst().getType());
        var query = statement.getBoundSql(Map.of("nowTime", "2026-12-12 19:35:00"));
        assertTrue(query.getSql().contains("SESSION_STATUS IN ('INITIATED', 'UPLOADING')"));
        assertTrue(query.getSql().contains("COALESCE(IS_DELETE, 0) = 0"));
        assertTrue(query.getSql().contains("EXPIRE_TIME <= ?"));
        var update = configuration.getMappedStatement(prefix + "updateSessionStatus").getBoundSql(Map.of(
                "sessionId", "session", "sessionStatus", "EXPIRED", "modifyTime", "2026-12-12 19:35:00", "modifier", "SYSTEM"));
        assertEquals(List.of("sessionStatus", "modifyTime", "modifier", "sessionId"),
                update.getParameterMappings().stream().map(mapping -> mapping.getProperty()).toList());
        assertTrue(update.getSql().contains("COALESCE(IS_DELETE, 0) = 0"));
    }
}
