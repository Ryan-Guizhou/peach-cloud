package com.peach.setting.service.impl;

import com.github.pagehelper.page.PageMethod;

import lombok.RequiredArgsConstructor;
import com.peach.setting.service.support.PlatformSettings;
import com.peach.setting.service.support.SettingVersionCache;

import com.github.pagehelper.PageInfo;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.PageResult;
import com.peach.common.constant.PubCommonConst;
import com.peach.common.util.DateUtil;
import com.peach.setting.dao.LanguageDao;
import com.peach.setting.dao.MultiMessageDao;
import com.peach.setting.dto.LanguageDTO;
import com.peach.setting.dto.MultiMessageDTO;
import com.peach.setting.entity.LanguageDO;
import com.peach.setting.entity.MultiMessageDO;
import com.peach.setting.qo.LanguageQO;
import com.peach.setting.qo.MulitMessageQO;
import com.peach.setting.service.IMultiMessageService;
import com.peach.setting.vo.LanguageVO;
import com.peach.setting.vo.MulitMessageVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 多语言服务实现。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 20:50
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MultiMessageServiceImpl implements IMultiMessageService {

    private final LanguageDao languageDao;

    private final SettingVersionCache settingVersionCache;

    private final MultiMessageDao multiMessageDao;

    @Override
    public PageResult<LanguageVO> languagePageList(LanguageQO qo) {
        fillCurrentOrg(qo);
        PageInfo<LanguageVO> pageInfo = PageMethod.startPage(qo.getPageNum(), qo.getPageSize())
                .doSelectPageInfo(() -> languageDao.selectByQO(qo));
        return new PageResult<>(pageInfo.getList(), pageInfo.getTotal());
    }

    @Override
    public LanguageVO languageSelectById(String id) {
        return settingVersionCache.read("languageDao", id, LanguageVO.class, () -> languageDao.selectById(id));
    }

    @Override
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void saveLanguage(LanguageDTO data) {
        PlatformSettings.requireActor();
        lockLanguages();
        validateLocale(data.getLanguageCode());
        LanguageDO languageDO = new LanguageDO();
        BeanUtils.copyProperties(data, languageDO);
        if (languageDO.getStatus() == null) {
            languageDO.setStatus(1);
        }
        if (languageDO.getDefaultFlag() == null) {
            languageDO.setDefaultFlag(0);
        }
        validateLanguage(languageDO);
        if (PubCommonConst.LOGIC_TRUE.equals(languageDO.getDefaultFlag())) {
            languageDao.clearDefaultFlag();
        }
        languageDO.setId(UniqueIdFacade.generateUuid());
        languageDO.fillCreateTime();
        languageDO.setOrgId(PlatformSettings.SCOPE);
        PlatformSettings.persist(() -> languageDao.insert(languageDO));
        requireLanguageInvariant();
        settingVersionCache.changed();
    }

    @Override
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void updateLanguage(LanguageDTO data) {
        PlatformSettings.requireActor();
        lockLanguages();
        LanguageDO languageDO = new LanguageDO();
        BeanUtils.copyProperties(data, languageDO);
        var existing = languageDao.selectById(languageDO.getId());
        if (existing == null) {
            throw new com.peach.common.exception.BusinessException("Platform setting was not found");
        }
        PlatformSettings.requireScope(existing.getOrgId());
        languageDO.setOrgId(PlatformSettings.SCOPE);
        languageDO.setLanguageCode(existing.getLanguageCode());
        languageDO.setStatus(data.getStatus() == null ? existing.getStatus() : data.getStatus());
        languageDO.setDefaultFlag(data.getDefaultFlag() == null ? existing.getDefaultFlag() : data.getDefaultFlag());
        validateLanguage(languageDO);
        if (Integer.valueOf(1).equals(existing.getDefaultFlag()) && Integer.valueOf(0).equals(languageDO.getDefaultFlag())) {
            throw new com.peach.common.exception.BusinessException("Choose another default language first");
        }
        if (Integer.valueOf(1).equals(languageDO.getDefaultFlag())) {
            languageDao.clearDefaultFlag();
        }
        languageDO.fillModifyTime();
        PlatformSettings.persist(() -> languageDao.updateById(languageDO));
        requireLanguageInvariant();
        settingVersionCache.changed();
    }

    @Override
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void deleteLanguage(List<String> ids) {
        PlatformSettings.requireActor();
        lockLanguages();
        for (String id : ids) {
            var existing = languageDao.selectById(id);
            if (existing == null) {
                throw new com.peach.common.exception.BusinessException("Platform setting was not found");
            }
            PlatformSettings.requireScope(existing.getOrgId());
            if ("zh_CN".equals(existing.getLanguageCode()) || Integer.valueOf(1).equals(existing.getDefaultFlag())) {
                throw new com.peach.common.exception.BusinessException("The baseline or default language cannot be deleted");
            }
        }
        languageDao.delByIds(ids);
        requireLanguageInvariant();
        settingVersionCache.changed();
    }

    @Override
    public PageResult<MulitMessageVO> messagePageList(MulitMessageQO qo) {
        fillCurrentOrg(qo);
        PageInfo<MulitMessageVO> pageInfo = PageMethod.startPage(qo.getPageNum(), qo.getPageSize())
                .doSelectPageInfo(() -> multiMessageDao.selectByQO(qo));
        return new PageResult<>(pageInfo.getList(), pageInfo.getTotal());
    }

    @Override
    public List<MulitMessageVO> messageListByKey(String messageKey) {
        return settingVersionCache.readList("multiMessageDao", messageKey, MulitMessageVO.class,
                () -> multiMessageDao.selectByMessageKey(messageKey)).stream()
                .filter(item -> !"NOTICE_CONTENT".equals(item.getMessageType())).toList();
    }

    @Override
    public MulitMessageVO messageSelectById(String id) {
        var message = settingVersionCache.read("multiMessageDao", id, MulitMessageVO.class, () -> multiMessageDao.selectById(id));
        if (message == null || "NOTICE_CONTENT".equals(message.getMessageType())) {
            throw new com.peach.common.exception.BusinessException("Translation was not found");
        }
        return message;
    }

    @Override
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void saveMessage(MultiMessageDTO data) {
        validateLocale(data.getLocale());
        if (data.getUsageScope() == null || !java.util.Set.of("FRONTEND", "BACKEND", "BOTH", "COMMON").contains(data.getUsageScope())) {
            throw new com.peach.common.exception.BusinessException("Invalid translation usage scope");
        }
        validateTranslationScope(data.getMessageType(), data.getUsageScope());
        MultiMessageDO multiMessageDO = new MultiMessageDO();
        BeanUtils.copyProperties(data, multiMessageDO);
        multiMessageDO.setId(UniqueIdFacade.generateUuid());
        multiMessageDO.fillCreateTime();
        PlatformSettings.requireActor();
        multiMessageDO.setOrgId(PlatformSettings.SCOPE);
        if (multiMessageDO.getStatus() == null) {
            multiMessageDO.setStatus(1);
        }
        PlatformSettings.persist(() -> multiMessageDao.insert(multiMessageDO));
        settingVersionCache.changed();
    }

    @Override
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void updateMessage(MultiMessageDTO data) {
        MultiMessageDO multiMessageDO = new MultiMessageDO();
        BeanUtils.copyProperties(data, multiMessageDO);
        multiMessageDO.setModifyTime(DateUtil.nowTime());
        var existing = multiMessageDao.selectById(multiMessageDO.getId());
        if (existing == null) {
            throw new com.peach.common.exception.BusinessException("Platform setting was not found");
        }
        PlatformSettings.requireScope(existing.getOrgId());
        multiMessageDO.setOrgId(PlatformSettings.SCOPE);
        multiMessageDO.setMessageKey(existing.getMessageKey());
        multiMessageDO.setLocale(existing.getLocale());
        if ("NOTICE_CONTENT".equals(existing.getMessageType())) {
            throw new com.peach.common.exception.BusinessException("Edit notice content through its draft");
        }
        if (data.getUsageScope() != null && !java.util.Set.of("FRONTEND", "BACKEND", "BOTH", "COMMON").contains(data.getUsageScope())) {
            throw new com.peach.common.exception.BusinessException("Invalid translation usage scope");
        }
        String type = data.getMessageType() == null ? existing.getMessageType() : data.getMessageType();
        String scope = data.getUsageScope() == null ? existing.getUsageScope() : data.getUsageScope();
        if (!java.util.Objects.equals(type, existing.getMessageType()) || !java.util.Objects.equals(scope, existing.getUsageScope())) {
            validateTranslationScope(type, scope);
        }
        PlatformSettings.persist(() -> multiMessageDao.updateById(multiMessageDO));
        settingVersionCache.changed();
    }

    @Override
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void deleteMessage(List<String> ids) {
        for (String id : ids) {
            var existing = multiMessageDao.selectById(id);
            if (existing == null) {
                throw new com.peach.common.exception.BusinessException("Platform setting was not found");
            }
            PlatformSettings.requireScope(existing.getOrgId());
            if ("NOTICE_CONTENT".equals(existing.getMessageType())) {
                throw new com.peach.common.exception.BusinessException("Notice content is retained with its draft");
            }
        }
        multiMessageDao.delByIds(ids);
        settingVersionCache.changed();
    }

    private void fillCurrentOrg(LanguageQO qo) {
        qo.setOrgId(PlatformSettings.SCOPE);
    }

    private void fillCurrentOrg(MulitMessageQO qo) {
        qo.setOrgId(PlatformSettings.SCOPE);
    }

    /** 基线语言行作为语言维护锁，缺失时拒绝在不完整基础数据上继续写入。 */
    private void lockLanguages() {
        if (languageDao.lockBaseline() == null) {
            throw new com.peach.common.exception.BusinessException("The baseline language is missing");
        }
    }

    /**
     * 校验合并后的语言状态，默认语言和简体中文必须启用。
     * @param language 完整语言状态
     */
    private void validateLanguage(LanguageDO language) {
        if (language.getStatus() == null || (language.getStatus() != 0 && language.getStatus() != 1)
                || language.getDefaultFlag() == null || (language.getDefaultFlag() != 0 && language.getDefaultFlag() != 1)) {
            throw new com.peach.common.exception.BusinessException("Language flags must be zero or one");
        }
        if (("zh_CN".equals(language.getLanguageCode()) || language.getDefaultFlag() == 1) && language.getStatus() != 1) {
            throw new com.peach.common.exception.BusinessException("The baseline and default languages must remain enabled");
        }
    }

    /** 在当前事务中证明基线有效且恰有一个启用默认语言，失败回滚维护操作。 */
    private void requireLanguageInvariant() {
        LanguageQO query = new LanguageQO();
        query.setOrgId(PlatformSettings.SCOPE);
        var active = languageDao.selectByQO(query).stream().filter(item -> Integer.valueOf(1).equals(item.getStatus())).toList();
        if (active.stream().noneMatch(item -> "zh_CN".equals(item.getLanguageCode()))
                || active.stream().filter(item -> Integer.valueOf(1).equals(item.getDefaultFlag())).count() != 1) {
            throw new com.peach.common.exception.BusinessException("Exactly one active default language is required");
        }
    }

    /**
     * 校验公共语言编码，拒绝无法稳定匹配的区域格式。
     * @param locale 请求语言编码
     */
    private void validateLocale(String locale) {
        if (locale == null || !locale.matches("[a-z]{2,3}_[A-Z]{2}")) {
            throw new com.peach.common.exception.BusinessException("Locale must use language_COUNTRY");
        }
    }

    /**
     * 限定新增或变更分类的发布方向。旧分类仍按历史使用范围发布。
     * @param type 文案类型
     * @param scope 使用范围
     */
    private void validateTranslationScope(String type, String scope) {
        boolean internal = "RESPONSE".equals(type) || "VALIDATION".equals(type) || "EXCEPTION".equals(type);
        if ((internal && !"BACKEND".equals(scope)) || ("FRONTEND".equals(type) && !"FRONTEND".equals(scope))) {
            throw new com.peach.common.exception.BusinessException("Invalid translation type and scope");
        }
    }
}
