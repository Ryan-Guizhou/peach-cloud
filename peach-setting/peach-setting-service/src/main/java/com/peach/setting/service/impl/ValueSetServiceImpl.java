package com.peach.setting.service.impl;

import com.github.pagehelper.PageInfo;
import com.github.pagehelper.page.PageMethod;
import com.peach.common.PageResult;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.DateUtil;
import com.peach.redission.repeat.annoation.RepeatLimit;
import com.peach.setting.common.constant.LoginOptionCodes;
import com.peach.setting.dao.ValueSetDao;
import com.peach.setting.dao.ValueSetItemDao;
import com.peach.setting.dto.ValueSetDTO;
import com.peach.setting.dto.ValueSetItemDTO;
import com.peach.setting.entity.ValueSetDO;
import com.peach.setting.entity.ValueSetItemDO;
import com.peach.setting.qo.ValueSetItemQO;
import com.peach.setting.qo.ValueSetQO;
import com.peach.setting.service.IQuickCodeService;
import com.peach.setting.service.IValueSetService;
import com.peach.setting.service.support.PlatformSettings;
import com.peach.setting.service.support.SettingVersionCache;
import com.peach.setting.vo.ValueSetItemVO;
import com.peach.setting.vo.ValueSetVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.Set;

/**
 * 值集服务实现。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 20:50
 */
@Slf4j
@Service
@Validated
@RequiredArgsConstructor
public class ValueSetServiceImpl implements IValueSetService {

    private final ValueSetDao valueSetDao;

    private final IQuickCodeService quickCodes;

    private final ValueSetItemDao valueSetItemDao;

    private final SettingVersionCache settingVersionCache;

    @Override
    public PageResult<ValueSetVO> pageList(ValueSetQO qo) {
        fillCurrentOrg(qo);
        PageInfo<ValueSetVO> pageInfo = PageMethod.startPage(qo.getPageNum(), qo.getPageSize())
                .doSelectPageInfo(() -> valueSetDao.selectByQO(qo));
        return new PageResult<>(pageInfo.getList(), pageInfo.getTotal());
    }

    @Override
    public ValueSetVO selectById(String id) {
        return settingVersionCache.read("valueSetDao", id, ValueSetVO.class, () -> valueSetDao.selectById(id));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    @RepeatLimit(name = "value-set", keys = {"#p0?.valueSetCode"},
            scoped = true, durationTime = RepeatLimit.INTERACTIVE_SECONDS)
    public void save(ValueSetDTO data) {
        ValueSetDO valueSetDO = new ValueSetDO();
        BeanUtils.copyProperties(data, valueSetDO);
        valueSetDO.setId(UniqueIdFacade.generateUuid());
        valueSetDO.fillCreateTime();
        PlatformSettings.requireActor();
        valueSetDO.setOrgId(PlatformSettings.SCOPE);
        if (valueSetDO.getSourceType() == null) {
            valueSetDO.setSourceType("CUSTOM");
        }
        if (valueSetDO.getStatus() == null) {
            valueSetDO.setStatus(1);
        }
        validateDefinition(valueSetDO);
        PlatformSettings.persist(() -> valueSetDao.insert(valueSetDO));
        settingVersionCache.changed();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void update(ValueSetDTO data) {
        ValueSetDO valueSetDO = new ValueSetDO();
        BeanUtils.copyProperties(data, valueSetDO);
        valueSetDO.setModifyTime(DateUtil.nowTime());
        var existing = valueSetDao.selectById(valueSetDO.getId());
        if (existing == null) {
            throw new BusinessException("Platform setting was not found");
        }
        PlatformSettings.requireScope(existing.getOrgId());
        valueSetDO.setOrgId(PlatformSettings.SCOPE);
        valueSetDO.setValueSetCode(existing.getValueSetCode());
        if (valueSetDO.getSourceType() == null) {
            valueSetDO.setSourceType(existing.getSourceType());
        }
        if (valueSetDO.getSourceCode() == null) {
            valueSetDO.setSourceCode(existing.getSourceCode());
        }
        validateDefinition(valueSetDO);
        PlatformSettings.persist(() -> valueSetDao.updateById(valueSetDO));
        settingVersionCache.changed();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void delete(List<String> ids) {
        for (String id : ids) {
            ValueSetVO valueSet = valueSetDao.selectById(id);
            if (valueSet != null && valueSet.getValueSetCode() != null) {
                valueSetItemDao.delByValueSetCode(valueSet.getValueSetCode());
            }
        }
        for (String id : ids) {
            var existing = valueSetDao.selectById(id);
            if (existing == null) {
                throw new BusinessException("Platform setting was not found");
            }
            PlatformSettings.requireScope(existing.getOrgId());
        }
        valueSetDao.delByIds(ids);
        settingVersionCache.changed();
    }

    @Override
    public PageResult<ValueSetItemVO> itemPageList(ValueSetItemQO qo) {
        fillCurrentOrg(qo);
        PageInfo<ValueSetItemVO> pageInfo = PageMethod.startPage(qo.getPageNum(), qo.getPageSize())
                .doSelectPageInfo(() -> valueSetItemDao.selectByQO(qo));
        return new PageResult<>(pageInfo.getList(), pageInfo.getTotal());
    }

    @Override
    public List<ValueSetItemVO> itemListByValueSetCode(String valueSetCode) {
        if (LOGIN_CONFIG_CODE.equals(valueSetCode)) {
            return settingVersionCache.readList(SettingVersionCache.LOGIN_OPTIONS, valueSetCode, ValueSetItemVO.class,
                    this::loadLoginOptions);
        }
        return settingVersionCache.readList(SettingVersionCache.VALUE_SET_ITEMS, valueSetCode, ValueSetItemVO.class,
                () -> valueSetItemDao.selectByValueSetCode(valueSetCode));
    }

    /**
     * 仅汇总登录页允许公开的参数，任一参数不可用时不缓存部分结果。
     */
    private List<ValueSetItemVO> loadLoginOptions() {
        var options = quickCodes.publicLoginOptions();
        return LoginOptionCodes.ALL.stream()
                .map(code -> {
                    ValueSetItemVO item = new ValueSetItemVO();
                    item.setValueSetCode(LOGIN_CONFIG_CODE);
                    // 值集项编码保持短名，与既有前端读取的 ITEM_CODE 对齐。
                    item.setItemCode(code.substring(code.indexOf('.') + 1));
                    item.setItemValue(options.get(code));
                    item.setStatus(1);
                    return item;
                }).toList();
    }

    @Override
    public ValueSetItemVO itemSelectById(String id) {
        return settingVersionCache.read("valueSetItemDao", id, ValueSetItemVO.class, () -> valueSetItemDao.selectById(id));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    @RepeatLimit(name = "value-set-item", keys = {"#p0?.valueSetCode", "#p0?.itemCode"},
            scoped = true, durationTime = RepeatLimit.INTERACTIVE_SECONDS)
    public void saveItem(ValueSetItemDTO data) {
        requireCustomSource(data.getValueSetCode());
        ValueSetItemDO valueSetItemDO = new ValueSetItemDO();
        BeanUtils.copyProperties(data, valueSetItemDO);
        valueSetItemDO.setId(UniqueIdFacade.generateUuid());
        valueSetItemDO.fillCreateTime();
        PlatformSettings.requireActor();
        valueSetItemDO.setOrgId(PlatformSettings.SCOPE);
        if (valueSetItemDO.getStatus() == null) {
            valueSetItemDO.setStatus(1);
        }
        if (valueSetItemDO.getVisibleFlag() == null) {
            valueSetItemDO.setVisibleFlag(1);
        }
        PlatformSettings.persist(() -> valueSetItemDao.insert(valueSetItemDO));
        settingVersionCache.changed();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void updateItem(ValueSetItemDTO data) {
        ValueSetItemDO valueSetItemDO = new ValueSetItemDO();
        BeanUtils.copyProperties(data, valueSetItemDO);
        valueSetItemDO.setModifyTime(DateUtil.nowTime());
        var existing = valueSetItemDao.selectById(valueSetItemDO.getId());
        if (existing == null) {
            throw new BusinessException("Platform setting was not found");
        }
        PlatformSettings.requireScope(existing.getOrgId());
        valueSetItemDO.setOrgId(PlatformSettings.SCOPE);
        requireCustomSource(existing.getValueSetCode());
        valueSetItemDO.setValueSetCode(existing.getValueSetCode());
        valueSetItemDO.setItemCode(existing.getItemCode());
        PlatformSettings.persist(() -> valueSetItemDao.updateById(valueSetItemDO));
        settingVersionCache.changed();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void deleteItem(List<String> ids) {
        for (String id : ids) {
            var existing = valueSetItemDao.selectById(id);
            if (existing == null) {
                throw new BusinessException("Platform setting was not found");
            }
            PlatformSettings.requireScope(existing.getOrgId());
        }
        valueSetItemDao.delByIds(ids);
        settingVersionCache.changed();
    }

    private void fillCurrentOrg(ValueSetQO qo) {
        qo.setOrgId(requireOrgId());
    }

    private void fillCurrentOrg(ValueSetItemQO qo) {
        qo.setOrgId(requireOrgId());
    }
    /**
     * 确认值集为自定义静态来源，登录兼容值集不能继续维护静态参数。
     *
     * @param code 待验证的稳定业务编码
     */
    private void requireCustomSource(String code) {
        ValueSetDO condition = new ValueSetDO();
        condition.setValueSetCode(code);
        var definitions = valueSetDao.select(condition);
        if (definitions.size() != 1 || !"CUSTOM".equals(definitions.getFirst().getSourceType())
                || LOGIN_CONFIG_CODE.equals(code)) {
            throw new BusinessException("Only custom value sets accept static items");
        }
    }

    /**
     * 校验值集来源类型及其必要引用，只允许注册的动态来源。
     *
     * @param value 待验证的完整配置定义
     */
    private void validateDefinition(ValueSetDO value) {
        if (value.getSourceType() == null || !Set.of("CUSTOM", "DICT", "DYNAMIC").contains(value.getSourceType())) {
            throw new BusinessException("Invalid value set source type");
        }
        if ("DICT".equals(value.getSourceType()) && (value.getSourceCode() == null || value.getSourceCode().isBlank())) {
            throw new BusinessException("Dictionary source is required");
        }
        if ("DYNAMIC".equals(value.getSourceType()) && (value.getSourceCode() == null
                || !Set.of("ORGANIZATION", "ROLE", "USER").contains(value.getSourceCode()))) {
            throw new BusinessException("Unsupported dynamic value source");
        }
    }

    private String requireOrgId() {
        return PlatformSettings.SCOPE;
    }
}
