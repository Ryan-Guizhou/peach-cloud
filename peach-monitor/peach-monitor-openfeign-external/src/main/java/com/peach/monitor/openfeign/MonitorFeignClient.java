package com.peach.monitor.openfeign;

import com.peach.common.constant.ServiceContextConstant;
import com.peach.common.constant.ServiceNameConstant;
import com.peach.common.constant.MonitorApiConstant;
import com.peach.monitor.openfeign.fallback.MonitorFeignClientFallbackFactory;
import org.springframework.cloud.openfeign.FeignClient;

/**
 * 绑定监控服务的 Feign 调用路径和降级工厂。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/2/9 15:01
 */
@FeignClient(
        contextId = ServiceContextConstant.MONITOR_SERVICE_CONTEXT,
        name = ServiceNameConstant.MONITOR_SERVICE,
        path = MonitorApiConstant.EXTERNAL_CLIENT_PREFIX,
        fallbackFactory = MonitorFeignClientFallbackFactory.class
)
public interface MonitorFeignClient {

}
