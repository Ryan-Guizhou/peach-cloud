package com.peach.auth.service.support;

import com.peach.common.util.StringUtil;

import com.peach.common.util.DateUtil;

/**
 * 查询与清理共享的六个自然月保留策略，不能通过任务参数缩短。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/30 16:00
 */
public final class LogRetentionPolicy {

    private LogRetentionPolicy() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 计算保守到秒的截止时间，保留截止点及之后的数据。
     *
     * @param now 应用所在时区的当前时间字符串，格式 yyyy-MM-dd HH:mm:ss
     * @return 六个自然月前的截止时间字符串，月末遵循 Java 日历规则
     */
    public static String cutoff(String now) {
        return StringUtil.dateToStrLong(DateUtil.parseLocalDateTime(now).minusMonths(6));
    }
}
