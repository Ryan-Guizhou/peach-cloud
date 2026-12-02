package com.peach.message.rest.internal;

import com.peach.common.response.Response;
import com.peach.message.dao.SiteMessageDao;
import com.peach.satoken.internal.TrustedServiceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 消息模块开通前核对实际表结构及消息 Redis 连接，不发布业务通知。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
@RestController
@RequiredArgsConstructor
public class TenantMessageReadinessController {

    private final SiteMessageDao dao;

    private final StringRedisTemplate redis;

    /**
     * 校验可信租户检查授权，并探测消息数据库和 Redis 的可用性。
     * @param tenantId 待检查租户标识
     * @return 就绪检查结果
     */
    @PostMapping("/message/internal/tenant/check")
    public Response check(@RequestParam String tenantId) {
        TrustedServiceContext.requireAction("tenant.check", tenantId);
        dao.countForTenant(tenantId);
        redis.opsForValue().get("peach:message:readiness");
        return Response.success();
    }
}
