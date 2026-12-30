package com.peach.monitor.rest.external;

import com.peach.common.constant.MonitorApiConstant;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 暴露给外部的监控服务接口。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/7/8 13:42
 */
@Slf4j
@RestController
@RequestMapping(MonitorApiConstant.EXTERNAL_MONITOR_PREFIX)
@Tag(name = "MonitorExternalController", description = "暴露给外部的监控服务接口")
public class MonitorExternalController {


}
