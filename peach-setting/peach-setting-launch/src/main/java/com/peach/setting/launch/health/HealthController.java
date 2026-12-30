package com.peach.setting.launch.health;

import com.peach.common.constant.SettingApiConstant;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 健康检查接口。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/24 15:17
 */
@Slf4j
@RestController
@RequestMapping(SettingApiConstant.ROOT)
@Tag(name = "系统设置健康管理接口", description = "健康检查接口")
public class HealthController {

    /**
     * 返回当前服务的健康状态。
     *
     * @return 服务标识与健康状态
     */
    @Operation(summary = "健康检查")
    @GetMapping(SettingApiConstant.HEALTH)
    public Map<String, Object> health() {
        Map<String, Object> map = new HashMap<>();
        map.put("status", "ok");
        map.put("application", "peach-setting");
        return map;
    }
}
