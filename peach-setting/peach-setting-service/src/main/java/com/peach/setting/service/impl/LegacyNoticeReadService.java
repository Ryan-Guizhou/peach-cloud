package com.peach.setting.service.impl;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.DateUtil;
import com.peach.setting.dao.NoticeDao;
import com.peach.setting.dao.NoticeReadRecordDao;
import com.peach.setting.entity.NoticeReadRecordDO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;

/**
 * 历史公告队列的幂等写入，记录和计数一起提交。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/27 17:57
 */
@Service
@RequiredArgsConstructor
@Validated
public class LegacyNoticeReadService {

    private final NoticeDao noticeDao;

    private final NoticeReadRecordDao noticeReadRecordDao;

    /**
     * 旧事件无机构字段，禁止在公告编码有歧义时任意选取一条。
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void persist(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String noticeCode,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String readUserId,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String readTime) {
        var notice = noticeDao.lockLegacyNotice(noticeCode);
        if (notice == null || notice.getOrgId() == null || notice.getOrgId().isBlank()) {
            throw new IllegalStateException("Legacy notice is unavailable");
        }
        if (noticeReadRecordDao.selectByNoticeCodeAndUserId(notice.getOrgId(), noticeCode, readUserId) != null) {
            return;
        }
        NoticeReadRecordDO readRecord = new NoticeReadRecordDO();
        readRecord.setId(UniqueIdFacade.nextId());
        readRecord.setNoticeCode(noticeCode);
        readRecord.setOrgId(notice.getOrgId());
        readRecord.setReadUserId(readUserId);
        readRecord.setReadTime(readTime);
        readRecord.setCreatedTime(DateUtil.nowTime());
        noticeReadRecordDao.insert(readRecord);
        if (noticeDao.incrementLegacyCount(notice.getOrgId(), notice.getId()) != 1) {
            throw new IllegalStateException("Legacy notice count update failed");
        }
    }
}
