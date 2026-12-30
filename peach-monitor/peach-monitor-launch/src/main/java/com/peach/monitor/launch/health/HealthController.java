package com.peach.monitor.launch.health;

import com.peach.common.constant.MonitorApiConstant;
import lombok.RequiredArgsConstructor;

import com.peach.common.response.Response;
import com.peach.monitor.entity.monitor.MonitorSnapshotDTO;
import com.peach.monitor.service.IMonitorRuntimeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 健康检查。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/11/25 17:47
 */
@RestController
@RequestMapping(MonitorApiConstant.ROOT)
@Tag(name = "HealthController", description = "健康检查")
@RequiredArgsConstructor
public class HealthController {

    private final IMonitorRuntimeService monitorRuntimeService;

    /**
     * 返回当前服务的健康状态。
     *
     * @return 监控运行快照中的健康信息
     */
    @GetMapping(MonitorApiConstant.HEALTH)
    @Operation(summary = "监控健康检查")
    public Response health() {
        MonitorSnapshotDTO snapshot = monitorRuntimeService.snapshot();

        Map<String, Object> healthInfo = new HashMap<String, Object>();
        healthInfo.put("status", "ok");
        healthInfo.put("application", snapshot.getServiceName());
        healthInfo.put("timestamp", snapshot.getTimestamp());
        healthInfo.put("uptimeMs", snapshot.getJvmInfo().get("uptimeMs"));
        healthInfo.put("databaseStatus", snapshot.getDatabaseInfo().get("status"));
        healthInfo.put("middlewareStatus", snapshot.getMiddlewareInfo());
        return Response.success(healthInfo);
    }
}
