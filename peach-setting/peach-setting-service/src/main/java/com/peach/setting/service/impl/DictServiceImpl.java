package com.peach.setting.service.impl;

import com.github.pagehelper.PageInfo;
import com.github.pagehelper.page.PageMethod;
import com.peach.common.PageResult;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.DateUtil;
import com.peach.redission.repeat.annoation.RepeatLimit;
import com.peach.setting.dao.DictItemDao;
import com.peach.setting.dao.DictTypeDao;
import com.peach.setting.dto.DictItemDTO;
import com.peach.setting.dto.DictTypeDTO;
import com.peach.setting.entity.DictItemDO;
import com.peach.setting.entity.DictTypeDO;
import com.peach.setting.qo.DictItemQO;
import com.peach.setting.qo.DictTypeQO;
import com.peach.setting.service.IDictService;
import com.peach.setting.service.support.PlatformSettings;
import com.peach.setting.service.support.SettingCatalog;
import com.peach.setting.vo.DictItemVO;
import com.peach.setting.vo.DictTypeVO;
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
 * 字典服务实现。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 20:50
 */
@Slf4j
@Service
@Validated
@RequiredArgsConstructor
public class DictServiceImpl implements IDictService {

    private final DictTypeDao dictTypeDao;

    private final DictItemDao dictItemDao;

    private final SettingCatalog catalog;

    @Override
    public PageResult<DictTypeVO> typePageList(DictTypeQO qo) {
        fillCurrentOrg(qo);
        PageInfo<DictTypeVO> pageInfo = PageMethod.startPage(qo.getPageNum(), qo.getPageSize())
                .doSelectPageInfo(() -> dictTypeDao.selectByQO(qo));
        return new PageResult<>(pageInfo.getList(), pageInfo.getTotal());
    }

    @Override
    public DictTypeVO typeSelectById(String id) {
        return catalog.read("dictTypeDao", id, DictTypeVO.class, () -> dictTypeDao.selectById(id));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    @RepeatLimit(name = "dict", keys = {"#p0?.dictCode"},
            scoped = true, durationTime = RepeatLimit.INTERACTIVE_SECONDS)
    public void saveType(DictTypeDTO data) {
        DictTypeDO dictTypeDO = new DictTypeDO();
        BeanUtils.copyProperties(data, dictTypeDO);
        dictTypeDO.setId(UniqueIdFacade.generateUuid());
        dictTypeDO.fillCreateTime();
        PlatformSettings.requireActor();
        dictTypeDO.setOrgId(PlatformSettings.SCOPE);
        if (dictTypeDO.getStatus() == null) {
            dictTypeDO.setStatus(1);
        }
        PlatformSettings.persist(() -> dictTypeDao.insert(dictTypeDO));
        catalog.dictionaryChanged(data.getDictCode());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void updateType(DictTypeDTO data) {
        DictTypeDO dictTypeDO = new DictTypeDO();
        BeanUtils.copyProperties(data, dictTypeDO);
        dictTypeDO.setModifyTime(DateUtil.nowTime());
        var existing = dictTypeDao.selectById(dictTypeDO.getId());
        if (existing == null) {
            throw new BusinessException("Platform setting was not found");
        }
        PlatformSettings.requireScope(existing.getOrgId());
        dictTypeDO.setOrgId(PlatformSettings.SCOPE);
        if (data.getDictCode() != null && !data.getDictCode().equals(existing.getDictCode())) {
            throw new BusinessException("Dictionary code cannot be changed");
        }
        PlatformSettings.persist(() -> dictTypeDao.updateById(dictTypeDO));
        catalog.dictionaryChanged(existing.getDictCode());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void deleteType(List<String> ids) {
        for (String id : ids) {
            DictTypeVO type = dictTypeDao.selectById(id);
            if (type != null && type.getDictCode() != null) {
                catalog.dictionaryChanged(type.getDictCode());
                protectBuiltIn(type.getDictCode());
                dictItemDao.delByDictCode(type.getDictCode());
            }
        }
        for (String id : ids) {
            var existing = dictTypeDao.selectById(id);
            if (existing == null) {
                throw new BusinessException("Platform setting was not found");
            }
            PlatformSettings.requireScope(existing.getOrgId());
        }
        dictTypeDao.delByIds(ids);

    }

    @Override
    public PageResult<DictItemVO> itemPageList(DictItemQO qo) {
        fillCurrentOrg(qo);
        PageInfo<DictItemVO> pageInfo = PageMethod.startPage(qo.getPageNum(), qo.getPageSize())
                .doSelectPageInfo(() -> dictItemDao.selectByQO(qo));
        return new PageResult<>(pageInfo.getList(), pageInfo.getTotal());
    }

    @Override
    public List<DictItemVO> itemListByDictCode(String dictCode) {
        return catalog.readList(SettingCatalog.DICT_ITEMS, dictCode, DictItemVO.class,
                () -> dictItemDao.selectByDictCode(dictCode));
    }

    @Override
    public DictItemVO itemSelectById(String id) {
        return catalog.read("dictItemDao", id, DictItemVO.class, () -> dictItemDao.selectById(id));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    @RepeatLimit(name = "dict-item", keys = {"#p0?.dictCode", "#p0?.itemCode"},
            scoped = true, durationTime = RepeatLimit.INTERACTIVE_SECONDS)
    public void saveItem(DictItemDTO data) {
        DictTypeDO condition = new DictTypeDO();
        condition.setDictCode(data.getDictCode());
        if (dictTypeDao.select(condition).isEmpty()) {
            throw new BusinessException("Dictionary was not found");
        }
        DictItemDO dictItemDO = new DictItemDO();
        BeanUtils.copyProperties(data, dictItemDO);
        dictItemDO.setId(UniqueIdFacade.generateUuid());
        dictItemDO.fillCreateTime();
        PlatformSettings.requireActor();
        dictItemDO.setOrgId(PlatformSettings.SCOPE);
        if (dictItemDO.getStatus() == null) {
            dictItemDO.setStatus(1);
        }
        PlatformSettings.persist(() -> dictItemDao.insert(dictItemDO));
        catalog.dictionaryChanged(data.getDictCode());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void updateItem(DictItemDTO data) {
        DictItemDO dictItemDO = new DictItemDO();
        BeanUtils.copyProperties(data, dictItemDO);
        dictItemDO.setModifyTime(DateUtil.nowTime());
        var existing = dictItemDao.selectById(dictItemDO.getId());
        if (existing == null) {
            throw new BusinessException("Platform setting was not found");
        }
        PlatformSettings.requireScope(existing.getOrgId());
        dictItemDO.setOrgId(PlatformSettings.SCOPE);
        if ((data.getItemCode() != null && !data.getItemCode().equals(existing.getItemCode()))
                || (data.getDictCode() != null && !data.getDictCode().equals(existing.getDictCode()))) {
            throw new BusinessException("Dictionary item identity cannot be changed");
        }
        PlatformSettings.persist(() -> dictItemDao.updateById(dictItemDO));
        catalog.dictionaryChanged(existing.getDictCode());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void deleteItem(List<String> ids) {
        for (String id : ids) {
            var existing = dictItemDao.selectById(id);
            if (existing == null) {
                throw new BusinessException("Platform setting was not found");
            }
            PlatformSettings.requireScope(existing.getOrgId());
            catalog.dictionaryChanged(existing.getDictCode());
        }
        for (String id : ids) {
            protectBuiltIn(dictItemDao.selectById(id).getDictCode());
        }
        dictItemDao.delByIds(ids);

    }

    private void fillCurrentOrg(DictTypeQO qo) {
        qo.setOrgId(requireOrgId());
    }

    private void fillCurrentOrg(DictItemQO qo) {
        qo.setOrgId(requireOrgId());
    }
    /**
     * 拒绝删除程序依赖的内置字典编码，其他字典仍由调用方验证范围。
     *
     * @param code 待验证的稳定业务编码
     */
    private void protectBuiltIn(String code) {
        if (Set.of("BOOLEAN_FLAG", "NOTICE_TYPE", "PUBLISH_STATUS", "MESSAGE_TYPE", "FILE_STATUS",
                "AUTH_STATUS", "SETTING_STATUS", "PARAM_TYPE", "SET_SOURCE", "TEXT_SCOPE", "TEXT_TYPE").contains(code)) {
            throw new BusinessException("Built-in dictionary codes cannot be removed");
        }
    }

    private String requireOrgId() {
        return PlatformSettings.SCOPE;
    }
}
