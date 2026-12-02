package com.peach.setting.service.impl;

import com.github.pagehelper.page.PageMethod;

import lombok.RequiredArgsConstructor;

import com.github.pagehelper.PageInfo;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.PageResult;
import com.peach.common.constant.PubCommonConst;
import com.peach.common.util.DateUtil;
import com.peach.common.util.ThrowUtil;
import com.peach.common.exception.BusinessException;
import com.peach.setting.service.support.SettingScope;
import com.peach.satoken.data.AuthorizationWriteGuard;
import org.springframework.transaction.annotation.Isolation;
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
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 多语言服务实现。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 20:50
 * @Description 多语言服务实现
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class MultiMessageServiceImpl implements IMultiMessageService {

    private final AuthorizationWriteGuard writeGuard;

    private final LanguageDao languageDao;

    private final MultiMessageDao multiMessageDao;

    @Override
    public PageResult<LanguageVO> languagePageList(LanguageQO qo) {
        fillCurrentTenantOrg(qo);
        PageInfo<LanguageVO> pageInfo = PageMethod.startPage(qo.getPageNum(), qo.getPageSize())
                .doSelectPageInfo(() -> languageDao.selectByQO(qo));
        return new PageResult<>(pageInfo.getList(), pageInfo.getTotal());
    }

    @Override

    public LanguageVO languageSelectById(String id) {
        var row = languageDao.selectById(id);
        ThrowUtil.throwIfNull(row, () -> new BusinessException("Setting record does not exist in current scope"));
        return row;
    }

    @Override

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void saveLanguage(LanguageDTO data) {
        writeGuard.requireCurrent();
        LanguageDO languageDO = new LanguageDO();
        BeanUtils.copyProperties(data, languageDO);
        if (PubCommonConst.LOGIC_TRUE.equals(languageDO.getDefaultFlag())) {
            languageDao.clearDefaultFlag();
        }
        languageDO.setId(UniqueIdFacade.generateUuid());
        languageDO.fillCreateTime(SettingScope.actor().getUserId());
        languageDao.insert(languageDO);
    }

    @Override

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void updateLanguage(LanguageDTO data) {
        writeGuard.requireCurrent();
        LanguageDO languageDO = new LanguageDO();
        BeanUtils.copyProperties(data, languageDO);
        if (PubCommonConst.LOGIC_TRUE.equals(languageDO.getDefaultFlag())) {
            languageDao.clearDefaultFlag();
        }
        languageDO.setModifyTime(DateUtil.nowTime());
        ThrowUtil.throwIfNull(languageDao.selectById(languageDO.getId()),
                () -> new BusinessException("Setting record does not exist in current scope"));
        languageDao.updateById(languageDO);
    }

    @Override

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void deleteLanguage(List<String> ids) {
        writeGuard.requireCurrent();
        ThrowUtil.throwIf(ids == null || ids.isEmpty() || ids.size() > 100
                        || ids.stream().distinct().count() != ids.size()
                        || languageDao.selectByIds(ids).size() != ids.size(),
                () -> new BusinessException("Setting selection contains inaccessible records"));
        languageDao.delByIds(ids);
    }

    @Override
    public PageResult<MulitMessageVO> messagePageList(MulitMessageQO qo) {
        fillCurrentTenantOrg(qo);
        PageInfo<MulitMessageVO> pageInfo = PageMethod.startPage(qo.getPageNum(), qo.getPageSize())
                .doSelectPageInfo(() -> multiMessageDao.selectByQO(qo));
        return new PageResult<>(pageInfo.getList(), pageInfo.getTotal());
    }

    @Override

    public List<MulitMessageVO> messageListByKey(String messageKey) {
        return multiMessageDao.selectByMessageKey(messageKey);
    }

    @Override

    public MulitMessageVO messageSelectById(String id) {
        var row = multiMessageDao.selectById(id);
        ThrowUtil.throwIfNull(row, () -> new BusinessException("Setting record does not exist in current scope"));
        return row;
    }

    @Override

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void saveMessage(MultiMessageDTO data) {
        writeGuard.requireCurrent();
        MultiMessageDO multiMessageDO = new MultiMessageDO();
        BeanUtils.copyProperties(data, multiMessageDO);
        requireLanguage(data.getLocale());
        multiMessageDO.setId(UniqueIdFacade.generateUuid());
        multiMessageDO.fillCreateTime(SettingScope.actor().getUserId());
        multiMessageDao.insert(multiMessageDO);
    }

    @Override

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void updateMessage(MultiMessageDTO data) {
        writeGuard.requireCurrent();
        MultiMessageDO multiMessageDO = new MultiMessageDO();
        BeanUtils.copyProperties(data, multiMessageDO);
        multiMessageDO.setModifyTime(DateUtil.nowTime());
        ThrowUtil.throwIfNull(multiMessageDao.selectById(multiMessageDO.getId()),
                () -> new BusinessException("Setting record does not exist in current scope"));
        if (data.getLocale() != null) {
            requireLanguage(data.getLocale());
        }
        multiMessageDao.updateById(multiMessageDO);
    }

    @Override

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void deleteMessage(List<String> ids) {
        writeGuard.requireCurrent();
        ThrowUtil.throwIf(ids == null || ids.isEmpty() || ids.size() > 100
                        || ids.stream().distinct().count() != ids.size()
                        || multiMessageDao.selectByIds(ids).size() != ids.size(),
                () -> new BusinessException("Setting selection contains inaccessible records"));
        multiMessageDao.delByIds(ids);
    }

    /**
     * 要求语言编码在当前作用域内唯一且可用。
     * @param code 语言编码
     */
    private void requireLanguage(String code) {
        LanguageDO query = new LanguageDO();
        query.setLanguageCode(code);
        ThrowUtil.throwIf(code == null || code.isBlank() || languageDao.select(query).size() != 1,
                () -> new BusinessException("Language is unavailable in the current scope"));
    }

    private void fillCurrentTenantOrg(LanguageQO qo) {
        qo.setTenantId(SettingScope.tenantId());
        qo.setOrgId(SettingScope.orgId());
    }

    private void fillCurrentTenantOrg(MulitMessageQO qo) {
        qo.setTenantId(SettingScope.tenantId());
        qo.setOrgId(SettingScope.orgId());
    }

}

