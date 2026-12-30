package com.peach.setting.service.impl;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.setting.dao.MultiMessageDao;
import com.peach.setting.dto.NoticeDTO;
import com.peach.setting.entity.MultiMessageDO;
import com.peach.setting.entity.NoticeDO;
import com.peach.setting.service.support.PlatformSettings;
import com.peach.setting.service.support.SettingCatalog;
import com.peach.setting.vo.MulitMessageVO;
import com.peach.setting.vo.NoticeVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 编辑公告的内容翻译；发布时另行冻结，不随公共语言包下发。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:40
 */
@Service
@RequiredArgsConstructor
@Validated
public class NoticeContentService {

    private final MultiMessageDao dao;

    private final SettingCatalog cache;

    /**
     * 为管理端编辑补齐草稿翻译，发布快照不经过此入口。
     *
     * @param value
     */
    public void populate(NoticeVO value) {
        populateAll(List.of(value));
    }

    /**
     * 按页批量补齐公告标题和正文翻译，避免列表逐条查询。
     *
     * @param notices 当前页公告
     */
    public void populateAll(List<NoticeVO> notices) {
        if (notices == null || notices.isEmpty()) {
            return;
        }
        Set<String> keys = new LinkedHashSet<>();
        for (NoticeVO notice : notices) {
            if (notice.getTitleMessageKey() != null) {
                keys.add(notice.getTitleMessageKey());
            }
            if (notice.getContentMessageKey() != null) {
                keys.add(notice.getContentMessageKey());
            }
        }
        if (keys.isEmpty()) {
            return;
        }
        Map<String, List<MulitMessageVO>> grouped = dao.selectByMessageKeys(new ArrayList<>(keys)).stream()
                .collect(Collectors.groupingBy(MulitMessageVO::getMessageKey));
        for (NoticeVO notice : notices) {
            applyLocale(notice, grouped.get(notice.getTitleMessageKey()), true);
            applyLocale(notice, grouped.get(notice.getContentMessageKey()), false);
        }
    }

    /**
     * 把已查出的标题或正文翻译写回公告视图。
     *
     * @param notice 当前公告
     * @param entries 对应消息键的多语言条目
     * @param title 是否写入标题字段
     */
    private void applyLocale(NoticeVO notice, List<MulitMessageVO> entries, boolean title) {
        if (entries == null) {
            return;
        }
        for (MulitMessageVO entry : entries) {
            if ("zh_CN".equals(entry.getLocale())) {
                if (title) {
                    notice.setTitleZh(entry.getMessageContent());
                } else {
                    notice.setContentZh(entry.getMessageContent());
                }
            } else if ("en_US".equals(entry.getLocale())) {
                if (title) {
                    notice.setTitleEn(entry.getMessageContent());
                } else {
                    notice.setContentEn(entry.getMessageContent());
                }
            }
        }
    }

    /**
     * 在公告写入事务内创建专属内容Key，兼容已有Key输入。
     */
    public void apply(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid NoticeDTO command,
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) NoticeDO target) {
        if (command.getTitleZh() == null && command.getContentZh() == null) {
            if (target.getId() == null || (command.getId() == null
                    && (target.getTitleMessageKey() == null || target.getContentMessageKey() == null))) {
                throw new BusinessException("Notice title and content are required");
            }
            return;
        }
        if (command.getTitleZh() == null || command.getTitleZh().isBlank()
                || command.getContentZh() == null || command.getContentZh().isBlank()) {
            throw new BusinessException("Simplified Chinese title and content are required");
        }
        String prefix = "notice.content." + target.getId() + "." + UniqueIdFacade.generateUuid();
        target.setTitleMessageKey(prefix + ".title");
        target.setContentMessageKey(prefix + ".body");
        insert(prefix + ".title", "zh_CN", command.getTitleZh());
        insert(prefix + ".body", "zh_CN", command.getContentZh());
        if (command.getTitleEn() != null && !command.getTitleEn().isBlank()) {
            insert(prefix + ".title", "en_US", command.getTitleEn());
        }
        if (command.getContentEn() != null && !command.getContentEn().isBlank()) {
            insert(prefix + ".body", "en_US", command.getContentEn());
        }
        cache.translationsChanged();
    }

    /**
     * 在公告事务中保存专属内容翻译，避免正文进入公共前端语言包。
     *
     * @param key 公告专属内容Key
     * @param locale 内容语言编码
     * @param content 公告标题或正文
     */
    private void insert(String key, String locale, String content) {
        MultiMessageDO value = new MultiMessageDO();
        value.setId(UniqueIdFacade.generateUuid());
        value.setMessageKey(key);
        value.setLocale(locale);
        value.setModuleCode("SETTING");
        value.setMessageType("NOTICE_CONTENT");
        value.setUsageScope("BACKEND");
        value.setMessageContent(content);
        value.setStatus(1);
        value.fillCreateTime();
        value.setOrgId(PlatformSettings.SCOPE);
        dao.insert(value);
    }
}
