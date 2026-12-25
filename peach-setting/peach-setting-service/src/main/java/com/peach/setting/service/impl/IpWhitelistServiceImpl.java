package com.peach.setting.service.impl;

import com.github.pagehelper.page.PageMethod;

import lombok.RequiredArgsConstructor;

import com.github.pagehelper.PageInfo;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.PageResult;
import com.peach.common.constant.PubCommonConst;
import com.peach.common.util.DateUtil;
import com.peach.setting.dao.IpWhitelistDao;
import com.peach.setting.dto.IpWhitelistDTO;
import com.peach.setting.entity.IpWhitelistDO;
import com.peach.setting.qo.IpWhitelistQO;
import com.peach.setting.service.IIpWhitelistService;
import com.peach.setting.vo.IpWhitelistVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import com.peach.common.util.IpNetwork;
import com.peach.setting.service.support.PlatformSettings;
import com.peach.setting.service.support.SettingVersionCache;
import com.peach.setting.service.support.SettingRevisionPublisher;

/**
 * IpWhitelist服务实现类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/12 00:00
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IpWhitelistServiceImpl implements IIpWhitelistService {

    private final IpWhitelistDao ipWhitelistDao;

    private final SettingVersionCache cache;

    private final SettingRevisionPublisher publisher;

    @Override
    public PageResult<IpWhitelistVO> pageList(IpWhitelistQO qo) {
        fillCurrentOrg(qo);
        PageInfo<IpWhitelistVO> pageInfo = PageMethod.startPage(qo.getPageNum(), qo.getPageSize())
                .doSelectPageInfo(() -> ipWhitelistDao.selectByQO(qo));
        return new PageResult<>(pageInfo.getList(), pageInfo.getTotal());
    }

    @Override
    public IpWhitelistVO selectById(String id) {
        IpWhitelistVO value = ipWhitelistDao.selectById(id);
        if (value == null) {
            throw new com.peach.common.exception.BusinessException("IP rule was not found");
        }
        PlatformSettings.requireScope(value.getOrgId());
        return value;
    }

    @Override
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void save(IpWhitelistDTO data) {
        IpWhitelistDO ipWhitelistDO = new IpWhitelistDO();
        BeanUtils.copyProperties(data, ipWhitelistDO);
        if (data.getIpAddress() != null) {
            ipWhitelistDO.setIpAddress(normalizeNetwork(data.getIpAddress()));
        }
        if (data.getStatus() != null && data.getStatus() != 0 && data.getStatus() != 1) {
            throw new com.peach.common.exception.BusinessException("Invalid IP rule status");
        }
        ipWhitelistDO.setId(UniqueIdFacade.generateUuid());
        PlatformSettings.requireActor();
        ipWhitelistDO.fillCreateTime();
        ipWhitelistDO.setOrgId(PlatformSettings.SCOPE);
        if (ipWhitelistDO.getStatus() == null) {
            ipWhitelistDO.setStatus(PubCommonConst.LOGIC_TRUE);
        }
        PlatformSettings.persist(() -> ipWhitelistDao.insert(ipWhitelistDO));
        cache.changed();
    }

    @Override
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void update(IpWhitelistDTO data) {
        IpWhitelistDO ipWhitelistDO = new IpWhitelistDO();
        BeanUtils.copyProperties(data, ipWhitelistDO);
        if (data.getIpAddress() != null) {
            ipWhitelistDO.setIpAddress(normalizeNetwork(data.getIpAddress()));
        }
        if (data.getStatus() != null && data.getStatus() != 0 && data.getStatus() != 1) {
            throw new com.peach.common.exception.BusinessException("Invalid IP rule status");
        }
        selectById(data.getId());
        ipWhitelistDO.setOrgId(PlatformSettings.SCOPE);
        ipWhitelistDO.setModifyTime(DateUtil.nowTime());
        PlatformSettings.persist(() -> ipWhitelistDao.updateById(ipWhitelistDO));
        cache.changed();
    }

    @Override
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void delete(List<String> ids) {
        ids.forEach(this::selectById);
        ipWhitelistDao.delByIds(ids);
        cache.changed();
    }

    @Override
    public void warmUpCache() {
        publisher.forcePublish();
    }

    /**
     * 规范化双栈地址或网段，非法输入返回业务错误，不记录用户提交的地址。
     * @param literal 地址或CIDR字面量
     * @return 规范化网段
     */
    private String normalizeNetwork(String literal) {
        try {
            return IpNetwork.parse(literal).toCidr();
        } catch (IllegalArgumentException exception) {
            throw new com.peach.common.exception.BusinessException("Invalid IP address or CIDR");
        }
    }

    private void fillCurrentOrg(IpWhitelistQO qo) {
        PlatformSettings.requireActor();
        qo.setOrgId(PlatformSettings.SCOPE);
    }

}
