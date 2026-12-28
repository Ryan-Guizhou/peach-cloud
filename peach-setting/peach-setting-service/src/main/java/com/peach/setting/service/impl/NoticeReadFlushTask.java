package com.peach.setting.service.impl;

import com.peach.redis.tool.RedisDao;
import com.peach.redis.manager.MultiCacheManagerService;
import com.peach.setting.common.enums.SettingConst;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 公告阅读记录定时落库任务。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 20:50
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NoticeReadFlushTask {

    /** 旧键模板中第一个变量之前的固定前缀。 */
    private static final String PREFIX = SettingConst.NOTICE_READ_PENDING_KEY_PREFIX.substring(0, SettingConst.NOTICE_READ_PENDING_KEY_PREFIX.indexOf('{'));

    /** 跨批次推进，坏记录保留但不会一直阻塞后续有效记录。 */
    private long offset;
    private final RedisDao redisDao;
    private final LegacyNoticeReadService legacyReads;
    private final MultiCacheManagerService multiCacheManagerService;

    /** 小批量读取，数据库提交后再确认。异常记录保留供后续重试。 */
    @Scheduled(fixedDelay = 15000)
    public void flushNoticeReadRecord() {
        String queue = SettingConst.NOTICE_READ_PENDING_LIST;
        var entries = redisDao.lRange(queue, offset, offset + 99);
        long pending = 0;
        for (Object item : entries) {
            pending++;
            String key = String.valueOf(item);
            if (!key.startsWith(PREFIX)) {
                log.warn("Unexpected legacy notice queue entry");
                continue;
            }
            String[] parts = key.substring(PREFIX.length()).split(":", 2);
            if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) {
                log.warn("Invalid legacy notice queue entry");
                continue;
            }
            try {
                Object value = redisDao.vGet(key);
                if (value == null) {
                    log.warn("Legacy notice timestamp is missing");
                    continue;
                }
                legacyReads.persist(parts[0], parts[1], String.valueOf(value));
                multiCacheManagerService.clear(SettingConst.CACHE_NOTICE);
                if (redisDao.lRemove(queue, 0, item) > 0) {
                    pending--;
                    redisDao.delete(key);
                }
            } catch (RuntimeException failure) {
                log.warn("Legacy notice read retained for retry, reason={}", failure.getClass().getSimpleName());
            }
        }
        offset = entries.size() < 100 ? 0 : offset + pending;
    }
}
