package com.peach.auth.service.support;

import com.peach.auth.dao.AuthLogDao;
import com.peach.auth.dao.LoginLogDao;
import com.peach.common.util.DateUtil;
import com.peach.log.dao.UserOperLogDao;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 按固定六个月保留期清理全租户日志，每次调用仅执行一条按时间比较的 DELETE。
 * <p>单次删除使用独立事务，SQL 和事务超时均为 30 秒；异常时回滚并向调度平台报告失败。
 * 不读取外部任务参数，不记录日志内容或数据库异常文本。</p>
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/30 16:00
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class LogRetentionService {
    private final UserOperLogDao userOperLogDao;
    private final AuthLogDao authLogDao;
    private final LoginLogDao loginLogDao;

    /**
     * 删除指定类型全部早于六个月前截止时间的日志，截止点本身保留。
     * @param type 固定日志类型
     * @return 本次删除数量
     * @throws InterruptedException 已中断时不开始删除，由调用方保留中断标记
     * @throws RuntimeException 数据库删除或提交失败，当前事务回滚
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class, timeout = 30)
    public int clean(LogRetentionType type) throws InterruptedException {
        Objects.requireNonNull(type, "Log type is required");
        if (Thread.currentThread().isInterrupted()) {
            throw new InterruptedException("Log retention interrupted");
        }
        String cutoff = LogRetentionPolicy.cutoff(DateUtil.nowTime());
        int deleted = switch (type) {
            case OPERATION -> userOperLogDao.deleteExpired(cutoff);
            case AUTHORIZATION -> authLogDao.deleteExpired(cutoff);
            case LOGIN -> loginLogDao.deleteExpired(cutoff);
        };
        log.info("Log retention deleted rows, type={}, cutoff={}, deletedRows={}", type, cutoff, deleted);
        return deleted;
    }
}
