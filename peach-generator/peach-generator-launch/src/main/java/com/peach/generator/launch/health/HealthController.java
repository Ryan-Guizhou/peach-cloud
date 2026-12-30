package com.peach.generator.launch.health;

import com.peach.common.constant.GeneratorApiConstant;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;


/**
 * 代码生成服务健康检查。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/11/25 17:47
 */
@Slf4j
@RestController
@RequestMapping(GeneratorApiConstant.ROOT)
@Tag(name = "HealthController", description = "代码生成服务健康检查")
public class HealthController {

    /**
     * 返回当前服务的健康状态。
     *
     * @return 服务标识与健康状态
     */
    @Operation(summary = "代码生成服务健康检查")
    @GetMapping(GeneratorApiConstant.HEALTH)
    public Map<String,Object> health() {
        Map<String,Object> map = new HashMap<>();
        map.put("status","ok");
        map.put("application","peach-generator");
        return map;
    }

}
