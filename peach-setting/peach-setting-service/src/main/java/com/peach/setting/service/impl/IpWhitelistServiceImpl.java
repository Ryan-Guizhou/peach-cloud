package com.peach.setting.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.pagehelper.PageInfo;
import com.github.pagehelper.page.PageMethod;
import com.peach.common.PageResult;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.ThrowUtil;
import com.peach.satoken.data.AuthorizationWriteGuard;
import com.peach.setting.dao.IpWhitelistDao;
import com.peach.setting.dto.IpWhitelistDTO;
import com.peach.setting.entity.IpWhitelistDO;
import com.peach.setting.qo.IpWhitelistQO;
import com.peach.setting.service.IIpWhitelistService;
import com.peach.setting.service.support.IpWhitelistScope;
import com.peach.setting.service.support.SettingScope;
import com.peach.setting.vo.IpWhitelistVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * IP 规则按真实域和范围存储，并以不可变读模型发布给网关。
 * 写前阻断，发布失败保留阻断；缺少规则与加载失败明确区分。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/2 01:00
 */
@Slf4j
@Indexed
@Service
@EnableScheduling
@RequiredArgsConstructor
public class IpWhitelistServiceImpl implements IIpWhitelistService {

    /** 授权域白名单策略的 Redis 键前缀。 */
    private static final String KEY_PREFIX = "peach:security:ip-policy:";

    private final IpWhitelistDao ipWhitelistDao;

    private final StringRedisTemplate redis;

    private final ObjectMapper objectMapper;

    private final AuthorizationWriteGuard writeGuard;

    private final PlatformTransactionManager transactionManager;

    @Override
    public PageResult<IpWhitelistVO> pageList(IpWhitelistQO query) {
        SettingScope.actor();
        PageInfo<IpWhitelistVO> page = PageMethod.startPage(query.getPageNum(), query.getPageSize())
                .doSelectPageInfo(() -> ipWhitelistDao.selectByQO(query));
        return new PageResult<>(page.getList(), page.getTotal());
    }

    @Override
    public IpWhitelistVO selectById(String id) {
        IpWhitelistVO row = ipWhitelistDao.selectById(id);
        ThrowUtil.throwIfNull(row, () -> new BusinessException("IP rule does not exist in the current scope"));
        return row;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void save(IpWhitelistDTO input) {
        beginChange();
        IpWhitelistDO row = new IpWhitelistDO();
        BeanUtils.copyProperties(input, row);
        row.setId(UniqueIdFacade.generateUuid());
        row.setIpAddress(normalize(input.getIpAddress()));
        row.setStatus(input.getStatus() == null ? 1 : input.getStatus());
        row.setDomainKey(SettingScope.domainKey());
        row.setScopeType(IpWhitelistScope.type());
        row.setScopeRef(IpWhitelistScope.ref());
        row.setTenantId(SettingScope.tenantId());
        row.setOrgId(SettingScope.orgId());
        row.setIsDelete(0);
        requireState(row.getStatus());
        row.fillCreateTime(SettingScope.actor().getUserId());
        ipWhitelistDao.insert(row);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(IpWhitelistDTO input) {
        beginChange();
        selectById(input.getId());
        IpWhitelistDO row = new IpWhitelistDO();
        BeanUtils.copyProperties(input, row);
        row.setIpAddress(normalize(input.getIpAddress()));
        row.setTenantId(SettingScope.tenantId());
        row.setOrgId(SettingScope.orgId());
        if (row.getStatus() != null) {
            requireState(row.getStatus());
        }
        row.fillModifyTime(SettingScope.actor().getUserId());
        ipWhitelistDao.updateById(row);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(List<String> ids) {
        beginChange();
        ThrowUtil.throwIf(ids == null || ids.isEmpty() || ids.size() > 100
                        || ids.stream().distinct().count() != ids.size()
                        || ipWhitelistDao.selectByIds(ids).size() != ids.size(),
                () -> new BusinessException("Select a bounded set of accessible IP rules"));
        ipWhitelistDao.delByIds(ids);
    }

    @Override
    public void warmUpCache() {
        recoverPolicies();
    }

    /** 恢复持久范围的读模型；不依赖缺失 key 或过期标记自动放开。 */
    @Scheduled(fixedDelayString = "${peach.security.ip-policy-recovery-delay-ms:5000}")
    public void recoverPolicies() {
        try {
            publish("PLATFORM");
            String after = "";
            while (true) {
                List<String> domains = ipWhitelistDao.policyDomains(after);
                if (domains.isEmpty()) {
                    return;
                }
                for (String domain : domains) {
                    publish(domain);
                }
                after = domains.getLast();
            }
        } catch (RuntimeException exception) {
            log.error("IP policy recovery pending, reason={}", exception.getClass().getSimpleName());
        }
    }

    /**
     * 校验当前授权并阻断旧白名单策略，在事务完成后重新发布策略。
     */
    private void beginChange() {
        writeGuard.requireCurrent();
        String domain = SettingScope.domainKey();
        redis.opsForValue().set(KEY_PREFIX + domain, "BLOCKED");
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                try {
                    publish(domain);
                } catch (RuntimeException exception) {
                    log.error("IP policy publication pending, scope={}, reason={}", domain,
                            exception.getClass().getSimpleName());
                }
            }
        });
    }

    /**
     * 在独立事务内获取发布锁，构建并发布指定授权域白名单策略。
     * @param domain 授权域键
     */
    private void publish(String domain) {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        transaction.executeWithoutResult(status -> {
            ThrowUtil.throwIf(ipWhitelistDao.lockPolicyPublication() == null,
                    () -> new BusinessException("Security recovery is not ready"));
            Map<String, List<String>> scopes = new LinkedHashMap<>();
            for (IpWhitelistVO row : ipWhitelistDao.selectPolicyRules(domain)) {
                String scope = switch (row.getScopeType()) {
                    case "PLATFORM" -> "PLATFORM";
                    case "TENANT" -> "TENANT";
                    case "ORG" -> "ORG:" + row.getScopeRef();
                    default -> throw new BusinessException("IP rule scope is invalid");
                };
                scopes.computeIfAbsent(scope, key -> new ArrayList<>()).add(normalize(row.getIpAddress()));
            }
            try {
                redis.opsForValue().set(KEY_PREFIX + domain,
                        objectMapper.writeValueAsString(Map.of("state", "READY", "scopes", scopes)));
            } catch (JsonProcessingException exception) {
                throw new BusinessException("IP policy publication failed");
            }
        });
    }

    private void requireState(Integer state) {
        ThrowUtil.throwIf(!Integer.valueOf(0).equals(state) && !Integer.valueOf(1).equals(state),
                () -> new BusinessException("IP rule state must be 0 or 1"));
    }

    /**
     * 校验并规范化精确 IP 地址，拒绝非地址字面量。
     * @param value 原始 IP 地址
     * @return 规范化地址
     */
    private String normalize(String value) {
        ThrowUtil.throwIf(value == null || value.isBlank() || !value.matches("[0-9a-fA-F:.]{2,64}")
                        || (!value.contains(".") && !value.contains(":")),
                () -> new BusinessException("An exact IP literal is required"));
        try {
            return InetAddress.getByName(value.trim()).getHostAddress();
        } catch (UnknownHostException exception) {
            throw new BusinessException("IP address is invalid");
        }
    }
}
