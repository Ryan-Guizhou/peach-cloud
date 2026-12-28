package com.peach.scheduler.service.internal;

import org.quartz.CronExpression;

import java.text.ParseException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.TimeZone;

/**
 * QuartzCron预览桥接。
 * Sonar S2143 已在根 {@code pom.xml} {@code sonar.issue.ignore.multicriteria} 中按文件忽略。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
public final class QuartzCronPreviewBridge {

    private QuartzCronPreviewBridge() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 通过 Quartz 推算后续触发时间。
     *
     * @param expression 表达式
     * @param timeZone 时区
     * @param limit 数量限制
     * @return 触发时刻列表
     */
    public static List<Instant> preview(String expression, String timeZone, int limit) throws ParseException {
        CronExpression cron = new CronExpression(expression);
        cron.setTimeZone(TimeZone.getTimeZone(timeZone == null ? "Asia/Shanghai" : timeZone));
        List<Instant> result = new ArrayList<>(limit);
        Date cursor = new Date();
        for (int i = 0; i < limit; i++) {
            cursor = cron.getNextValidTimeAfter(cursor);
            if (cursor == null) {
                break;
            }
            result.add(cursor.toInstant());
        }
        return result;
    }
}
