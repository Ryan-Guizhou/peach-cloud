package com.peach.setting.service.impl;

import com.peach.common.exception.LockException;
import com.peach.common.util.desensitize.DesensitizeUtil;
import com.peach.redis.manager.MultiCacheManagerService;
import com.peach.redis.tool.RedisDao;
import com.peach.redission.distrbutedlock.locker.LockType;
import com.peach.redission.distrbutedlock.support.DistributedLockTemplate;
import com.peach.redission.distrbutedlock.support.LockScope;
import com.peach.setting.common.constant.SettingConst;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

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

    /**
     * 已读回执去重键的固定前缀，取自常量模板中占位符之前的部分。
     */
    private static final String PREFIX = SettingConst.NOTICE_READ_PENDING_KEY_PREFIX.substring(0, SettingConst.NOTICE_READ_PENDING_KEY_PREFIX.indexOf('{'));

    private final DistributedLockTemplate locks;
    private long offset;

    private final RedisDao redisDao;

    private final LegacyNoticeReadService legacyReads;

    private final MultiCacheManagerService multiCacheManagerService;

    /**
     * 周期批量消费暂存的已读回执，逐条落库并推进游标，无法匹配的旧格式条目只记录告警。
     */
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
                if (locks.call("notice-read", new String[]{LockScope.resource(key)}, LockType.REENTRANT,
                        0, TimeUnit.SECONDS, () -> flushEntry(queue, item, key, parts))) {
                    pending--;
                }
            } catch (LockException busy) {
                log.debug("Legacy notice read is being processed by another worker");
            } catch (RuntimeException failure) {
                log.warn("Legacy notice read retained for retry", DesensitizeUtil.forLog(failure));
            }
        }
        offset = entries.size() < 100 ? 0 : offset + pending;
    }

    /**
     * 在单条记录锁内持久化历史已读时间，数据库提交后才移除队列项。
     *
     * @param queue 历史队列名
     * @param item 原始队列元素
     * @param key 已读时间缓存键
     * @param parts 校验后的公告与用户标识
     * @return 是否已移除历史记录
     */
    private boolean flushEntry(String queue, Object item, String key, String[] parts) {
        Object value = redisDao.vGet(key);
        if (value == null) {
            log.warn("Legacy notice timestamp is missing");
            return false;
        }
        legacyReads.persist(parts[0], parts[1], String.valueOf(value));
        multiCacheManagerService.clear(SettingConst.CACHE_NOTICE);
        if (redisDao.lRemove(queue, 0, item) == 0) {
            return false;
        }
        redisDao.delete(key);
        return true;
    }
}
