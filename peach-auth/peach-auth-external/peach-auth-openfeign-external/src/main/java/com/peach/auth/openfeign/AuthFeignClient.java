package com.peach.auth.openfeign;

import org.springframework.stereotype.Indexed;
import com.peach.common.constant.ServiceContextConstant;
import com.peach.common.constant.ServiceNameConstant;
import com.peach.common.constant.ServicePathConstant;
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
@Indexed
@FeignClient(
    contextId = ServiceContextConstant.AUTH_SERVICE_CONTEXT,
    name = ServiceNameConstant.AUTH_SERVICE,
    path = ServicePathConstant.AUTH_PATH_SERVICE,
    fallbackFactory = AuthFeignClientFallbackFactory.class
)
public interface AuthFeignClient {

    /**
     * 按路由 ID 查询路由；远程调用失败时由降级工厂返回失败响应。
     *
     * @param routerId 路由 ID
     * @return 路由信息
     */
    @GetMapping("/router/{routerId}")
    Response getRouterInfo(@PathVariable("routerId") String routerId);

    /**
     * 按角色 ID 查询角色；远程调用失败时由降级工厂返回失败响应。
     *
     * @param roleId 角色 ID
     * @return 角色信息
     */
    @GetMapping("/role/{roleId}")
    Response getRoleInfo(@PathVariable("roleId") String roleId);
}

