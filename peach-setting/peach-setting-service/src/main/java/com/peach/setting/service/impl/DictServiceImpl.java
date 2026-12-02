package com.peach.setting.service.impl;

import com.github.pagehelper.page.PageMethod;

import lombok.RequiredArgsConstructor;

import com.github.pagehelper.PageInfo;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.PageResult;
import com.peach.setting.service.support.SettingScope;
import com.peach.satoken.data.AuthorizationWriteGuard;
import java.util.Objects;
import org.springframework.transaction.annotation.Isolation;
import com.peach.common.util.DateUtil;
import com.peach.common.util.ThrowUtil;
import com.peach.common.exception.BusinessException;
import com.peach.setting.dao.DictItemDao;
import com.peach.setting.dao.DictTypeDao;
import com.peach.setting.dto.DictItemDTO;
import com.peach.setting.dto.DictTypeDTO;
import com.peach.setting.entity.DictItemDO;
import com.peach.setting.entity.DictTypeDO;
import com.peach.setting.qo.DictItemQO;
import com.peach.setting.qo.DictTypeQO;
import com.peach.setting.service.IDictService;
import com.peach.setting.vo.DictItemVO;
import com.peach.setting.vo.DictTypeVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 字典服务实现。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 20:50
 * @Description 字典服务实现
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class DictServiceImpl implements IDictService {

    private final AuthorizationWriteGuard writeGuard;

    private final DictTypeDao dictTypeDao;

    private final DictItemDao dictItemDao;

    @Override
    public PageResult<DictTypeVO> typePageList(DictTypeQO qo) {
        fillCurrentTenantOrg(qo);
        PageInfo<DictTypeVO> pageInfo = PageMethod.startPage(qo.getPageNum(), qo.getPageSize())
                .doSelectPageInfo(() -> dictTypeDao.selectByQO(qo));
        return new PageResult<>(pageInfo.getList(), pageInfo.getTotal());
    }

    @Override

    public DictTypeVO typeSelectById(String id) {
        var row = dictTypeDao.selectById(id);
        ThrowUtil.throwIfNull(row, () -> new BusinessException("Setting record does not exist in current scope"));
        return row;
    }

    @Override

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void saveType(DictTypeDTO data) {
        writeGuard.requireCurrent();
        DictTypeDO dictTypeDO = new DictTypeDO();
        BeanUtils.copyProperties(data, dictTypeDO);
        dictTypeDO.setId(UniqueIdFacade.generateUuid());
        dictTypeDO.fillCreateTime(SettingScope.actor().getUserId());
        dictTypeDao.insert(dictTypeDO);
    }

    @Override

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void updateType(DictTypeDTO data) {
        writeGuard.requireCurrent();
        DictTypeDO dictTypeDO = new DictTypeDO();
        BeanUtils.copyProperties(data, dictTypeDO);
        dictTypeDO.setModifyTime(DateUtil.nowTime());
        ThrowUtil.throwIfNull(dictTypeDao.selectById(dictTypeDO.getId()),
                () -> new BusinessException("Setting record does not exist in current scope"));
        DictTypeVO existing = dictTypeDao.selectById(dictTypeDO.getId());
        ThrowUtil.throwIf(data.getDictCode() != null && !Objects.equals(data.getDictCode(), existing.getDictCode()),
                () -> new BusinessException("Dictionary business code is immutable"));
        dictTypeDao.updateById(dictTypeDO);
    }

    @Override

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void deleteType(List<String> ids) {
        writeGuard.requireCurrent();
        ThrowUtil.throwIf(ids == null || ids.isEmpty() || ids.size() > 100,
                () -> new BusinessException("Select a bounded set of dictionary records"));
        for (String id : ids) {
            DictTypeVO type = dictTypeDao.selectById(id);
            if (type != null && type.getDictCode() != null) {
                dictItemDao.delByDictCode(type.getDictCode());
            }
        }
        ThrowUtil.throwIf(ids == null || ids.isEmpty() || ids.size() > 100
                        || ids.stream().distinct().count() != ids.size()
                        || dictTypeDao.selectByIds(ids).size() != ids.size(),
                () -> new BusinessException("Setting selection contains inaccessible records"));
        dictTypeDao.delByIds(ids);
    }

    @Override
    public PageResult<DictItemVO> itemPageList(DictItemQO qo) {
        fillCurrentTenantOrg(qo);
        PageInfo<DictItemVO> pageInfo = PageMethod.startPage(qo.getPageNum(), qo.getPageSize())
                .doSelectPageInfo(() -> dictItemDao.selectByQO(qo));
        return new PageResult<>(pageInfo.getList(), pageInfo.getTotal());
    }

    @Override

    public List<DictItemVO> itemListByDictCode(String dictCode) {
        return dictItemDao.selectByDictCode(dictCode);
    }

    @Override

    public DictItemVO itemSelectById(String id) {
        var row = dictItemDao.selectById(id);
        ThrowUtil.throwIfNull(row, () -> new BusinessException("Setting record does not exist in current scope"));
        return row;
    }

    @Override

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void saveItem(DictItemDTO data) {
        writeGuard.requireCurrent();
        DictItemDO dictItemDO = new DictItemDO();
        BeanUtils.copyProperties(data, dictItemDO);
        requireDictionary(data.getDictCode());
        dictItemDO.setId(UniqueIdFacade.generateUuid());
        dictItemDO.fillCreateTime(SettingScope.actor().getUserId());
        dictItemDao.insert(dictItemDO);
    }

    @Override

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void updateItem(DictItemDTO data) {
        writeGuard.requireCurrent();
        DictItemDO dictItemDO = new DictItemDO();
        BeanUtils.copyProperties(data, dictItemDO);
        dictItemDO.setModifyTime(DateUtil.nowTime());
        ThrowUtil.throwIfNull(dictItemDao.selectById(dictItemDO.getId()),
                () -> new BusinessException("Setting record does not exist in current scope"));
        var existing = dictItemDao.selectById(dictItemDO.getId());
        ThrowUtil.throwIf(data.getDictCode() != null && !Objects.equals(data.getDictCode(), existing.getDictCode()),
                () -> new BusinessException("Dictionary item cannot change its parent"));
        dictItemDao.updateById(dictItemDO);
    }

    @Override

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void deleteItem(List<String> ids) {
        writeGuard.requireCurrent();
        ThrowUtil.throwIf(ids == null || ids.isEmpty() || ids.size() > 100
                        || ids.stream().distinct().count() != ids.size()
                        || dictItemDao.selectByIds(ids).size() != ids.size(),
                () -> new BusinessException("Setting selection contains inaccessible records"));
        dictItemDao.delByIds(ids);
    }

    private void fillCurrentTenantOrg(DictTypeQO qo) {
        qo.setTenantId(requireTenantId());
        qo.setOrgId(requireOrgId());
    }

    private void fillCurrentTenantOrg(DictItemQO qo) {
        qo.setTenantId(requireTenantId());
        qo.setOrgId(requireOrgId());
    }

    /**
     * 要求父级字典在当前作用域内唯一且可用。
     * @param code 父级字典编码
     */
    private void requireDictionary(String code) {
        DictTypeDO query = new DictTypeDO();
        query.setDictCode(code);
        ThrowUtil.throwIf(code == null || code.isBlank() || dictTypeDao.select(query).size() != 1,
                () -> new BusinessException("Parent dictionary is unavailable in the current scope"));
    }

    private String requireTenantId() {
        return SettingScope.tenantId();
    }

    private String requireOrgId() {
        return SettingScope.orgId();
    }
}
