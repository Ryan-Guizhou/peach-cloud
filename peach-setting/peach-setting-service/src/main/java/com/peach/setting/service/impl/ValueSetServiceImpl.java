package com.peach.setting.service.impl;

import com.github.pagehelper.page.PageMethod;

import lombok.RequiredArgsConstructor;

import com.github.pagehelper.PageInfo;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.PageResult;
import com.peach.common.util.DateUtil;
import com.peach.common.util.ThrowUtil;
import com.peach.common.exception.BusinessException;
import com.peach.setting.service.support.SettingScope;
import com.peach.satoken.data.AuthorizationWriteGuard;
import java.util.Objects;
import org.springframework.transaction.annotation.Isolation;
import com.peach.setting.dao.ValueSetDao;
import com.peach.setting.dao.ValueSetItemDao;
import com.peach.setting.dto.ValueSetDTO;
import com.peach.setting.dto.ValueSetItemDTO;
import com.peach.setting.entity.ValueSetDO;
import com.peach.setting.entity.ValueSetItemDO;
import com.peach.setting.qo.ValueSetItemQO;
import com.peach.setting.qo.ValueSetQO;
import com.peach.setting.service.IValueSetService;
import com.peach.setting.vo.ValueSetItemVO;
import com.peach.setting.vo.ValueSetVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 值集服务实现。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 20:50
 * @Description 值集服务实现
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class ValueSetServiceImpl implements IValueSetService {

    private final AuthorizationWriteGuard writeGuard;

    private final ValueSetDao valueSetDao;

    private final ValueSetItemDao valueSetItemDao;

    @Override
    public PageResult<ValueSetVO> pageList(ValueSetQO qo) {
        fillCurrentTenantOrg(qo);
        PageInfo<ValueSetVO> pageInfo = PageMethod.startPage(qo.getPageNum(), qo.getPageSize())
                .doSelectPageInfo(() -> valueSetDao.selectByQO(qo));
        return new PageResult<>(pageInfo.getList(), pageInfo.getTotal());
    }

    @Override

    public ValueSetVO selectById(String id) {
        var row = valueSetDao.selectById(id);
        ThrowUtil.throwIfNull(row, () -> new BusinessException("Setting record does not exist in current scope"));
        return row;
    }

    @Override

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void save(ValueSetDTO data) {
        writeGuard.requireCurrent();
        ValueSetDO valueSetDO = new ValueSetDO();
        BeanUtils.copyProperties(data, valueSetDO);
        valueSetDO.setId(UniqueIdFacade.generateUuid());
        valueSetDO.fillCreateTime(SettingScope.actor().getUserId());
        valueSetDao.insert(valueSetDO);
    }

    @Override

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void update(ValueSetDTO data) {
        writeGuard.requireCurrent();
        ValueSetDO valueSetDO = new ValueSetDO();
        BeanUtils.copyProperties(data, valueSetDO);
        valueSetDO.setModifyTime(DateUtil.nowTime());
        ThrowUtil.throwIfNull(valueSetDao.selectById(valueSetDO.getId()),
                () -> new BusinessException("Setting record does not exist in current scope"));
        ValueSetVO existing = valueSetDao.selectById(valueSetDO.getId());
        ThrowUtil.throwIf(data.getValueSetCode() != null && !Objects.equals(data.getValueSetCode(), existing.getValueSetCode()),
                () -> new BusinessException("Value-set business code is immutable"));
        valueSetDao.updateById(valueSetDO);
    }

    @Override

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void delete(List<String> ids) {
        writeGuard.requireCurrent();
        ThrowUtil.throwIf(ids == null || ids.isEmpty() || ids.size() > 100,
                () -> new BusinessException("Select a bounded set of value-set records"));
        for (String id : ids) {
            ValueSetVO valueSet = valueSetDao.selectById(id);
            if (valueSet != null && valueSet.getValueSetCode() != null) {
                valueSetItemDao.delByValueSetCode(valueSet.getValueSetCode());
            }
        }
        ThrowUtil.throwIf(ids == null || ids.isEmpty() || ids.size() > 100
                        || ids.stream().distinct().count() != ids.size()
                        || valueSetDao.selectByIds(ids).size() != ids.size(),
                () -> new BusinessException("Setting selection contains inaccessible records"));
        valueSetDao.delByIds(ids);
    }

    @Override
    public PageResult<ValueSetItemVO> itemPageList(ValueSetItemQO qo) {
        fillCurrentTenantOrg(qo);
        PageInfo<ValueSetItemVO> pageInfo = PageMethod.startPage(qo.getPageNum(), qo.getPageSize())
                .doSelectPageInfo(() -> valueSetItemDao.selectByQO(qo));
        return new PageResult<>(pageInfo.getList(), pageInfo.getTotal());
    }

    @Override

    public List<ValueSetItemVO> itemListByValueSetCode(String valueSetCode) {
        return valueSetItemDao.selectByValueSetCode(valueSetCode);
    }

    @Override

    public ValueSetItemVO itemSelectById(String id) {
        var row = valueSetItemDao.selectById(id);
        ThrowUtil.throwIfNull(row, () -> new BusinessException("Setting record does not exist in current scope"));
        return row;
    }

    @Override

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void saveItem(ValueSetItemDTO data) {
        writeGuard.requireCurrent();
        ValueSetItemDO valueSetItemDO = new ValueSetItemDO();
        BeanUtils.copyProperties(data, valueSetItemDO);
        requireValueSet(data.getValueSetCode());
        valueSetItemDO.setId(UniqueIdFacade.generateUuid());
        valueSetItemDO.fillCreateTime(SettingScope.actor().getUserId());
        valueSetItemDao.insert(valueSetItemDO);
    }

    @Override

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void updateItem(ValueSetItemDTO data) {
        writeGuard.requireCurrent();
        ValueSetItemDO valueSetItemDO = new ValueSetItemDO();
        BeanUtils.copyProperties(data, valueSetItemDO);
        valueSetItemDO.setModifyTime(DateUtil.nowTime());
        ThrowUtil.throwIfNull(valueSetItemDao.selectById(valueSetItemDO.getId()),
                () -> new BusinessException("Setting record does not exist in current scope"));
        var existing = valueSetItemDao.selectById(valueSetItemDO.getId());
        ThrowUtil.throwIf(data.getValueSetCode() != null && !Objects.equals(data.getValueSetCode(), existing.getValueSetCode()),
                () -> new BusinessException("Value-set item cannot change its parent"));
        valueSetItemDao.updateById(valueSetItemDO);
    }

    @Override

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void deleteItem(List<String> ids) {
        writeGuard.requireCurrent();
        ThrowUtil.throwIf(ids == null || ids.isEmpty() || ids.size() > 100
                        || ids.stream().distinct().count() != ids.size()
                        || valueSetItemDao.selectByIds(ids).size() != ids.size(),
                () -> new BusinessException("Setting selection contains inaccessible records"));
        valueSetItemDao.delByIds(ids);
    }

    private void fillCurrentTenantOrg(ValueSetQO qo) {
        qo.setTenantId(requireTenantId());
        qo.setOrgId(requireOrgId());
    }

    private void fillCurrentTenantOrg(ValueSetItemQO qo) {
        qo.setTenantId(requireTenantId());
        qo.setOrgId(requireOrgId());
    }

    /**
     * 要求父级值集在当前作用域内唯一且可用。
     * @param code 父级值集编码
     */
    private void requireValueSet(String code) {
        ValueSetDO query = new ValueSetDO();
        query.setValueSetCode(code);
        ThrowUtil.throwIf(code == null || code.isBlank() || valueSetDao.select(query).size() != 1,
                () -> new BusinessException("Parent value-set is unavailable in the current scope"));
    }

    private String requireTenantId() {
        return SettingScope.tenantId();
    }

    private String requireOrgId() {
        return SettingScope.orgId();
    }
}

