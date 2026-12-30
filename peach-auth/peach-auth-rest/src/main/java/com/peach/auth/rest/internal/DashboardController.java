package com.peach.auth.rest.internal;

import com.peach.common.constant.AuthApiConstant;
import com.peach.auth.service.impl.DashboardService;
import com.peach.common.response.Response;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 工作台页面浏览上报与统计查询。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/25 21:10
 */
@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(AuthApiConstant.DASHBOARD_PREFIX)
@Tag(name = "DashboardController", description = "工作台统计")
public class DashboardController {
    private final DashboardService service;

    /**
     * 上报当前页面浏览，不接受外部身份或计数。
     */
    @PostMapping(AuthApiConstant.VISIT)
    @Operation(summary = "记录一次页面浏览")
    public Response visit() {
        service.visit();
        return Response.success();
    }

    /**
     * 查询当前机构最近一周或三十天的统计。
     */
    @GetMapping(AuthApiConstant.ORGANIZATION)
    @Operation(summary = "查询本机构看板")
    public Response organization(@RequestParam(value = "days", defaultValue = "7") int days) {
        return Response.success(service.organization(days));
    }

    /**
     * 查询全系统最近一周或三十天的统计。
     */
    @GetMapping(AuthApiConstant.GLOBAL)
    @Operation(summary = "查询全系统看板")
    public Response global(@RequestParam(value = "days", defaultValue = "7") int days) {
        return Response.success(service.global(days));
    }
}
