package com.peach.message.launch.health;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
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
@Slf4j
@RestController
@RequestMapping("/message")
@Tag(name = "HealthController", description = "健康检查")
public class HealthController {

    /**
     * 响应消息服务健康探测。
     *
     * @return 健康状态字段
     */
    @GetMapping("/health")
    @Operation(summary = "消息服务健康检查")
    public Map<String,Object> health() {
        Map<String,Object> map = new HashMap<>();
        map.put("status","ok");
        map.put("application","peach-message");
        return map;
    }


}
