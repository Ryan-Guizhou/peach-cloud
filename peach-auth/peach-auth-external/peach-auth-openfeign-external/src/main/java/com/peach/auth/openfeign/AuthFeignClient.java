package com.peach.auth.openfeign;

import com.peach.common.constant.AuthApiConstant;
import com.peach.common.constant.ServiceContextConstant;
import com.peach.common.constant.ServiceNameConstant;
import com.peach.common.response.Response;
import com.peach.auth.openfeign.fallback.AuthFeignClientFallbackFactory;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;



/**
 * 认证服务的 Feign 客户端，只暴露已经被远程调用的路由和角色查询。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/2/1 15:00
 */
@FeignClient(
    contextId = ServiceContextConstant.AUTH_SERVICE_CONTEXT,
    name = ServiceNameConstant.AUTH_SERVICE,
    path = AuthApiConstant.EXTERNAL_PREFIX,
    fallbackFactory = AuthFeignClientFallbackFactory.class
)
public interface AuthFeignClient {

    /**
     * 按路由 ID 查询路由；远程调用失败时由降级工厂返回失败响应。
     *
     * @param routerId 路由 ID
     * @return 路由信息
     */
    @GetMapping(AuthApiConstant.ROUTER_ROUTER_ID)
    Response getRouterInfo(@PathVariable("routerId") String routerId);

    /**
     * 按角色 ID 查询角色；远程调用失败时由降级工厂返回失败响应。
     *
     * @param roleId 角色 ID
     * @return 角色信息
     */
    @GetMapping(AuthApiConstant.ROLE_ROLE_ID)
    Response getRoleInfo(@PathVariable("roleId") String roleId);
}

