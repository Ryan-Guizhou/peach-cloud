package com.peach.auth.rest.internal;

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
@RequestMapping("/auth/dashboard")
@Tag(name = "DashboardController", description = "工作台统计")
public class DashboardController {

    private final DashboardService service;

    @PostMapping("/visit")
    @Operation(summary = "记录一次页面浏览")
    public Response visit() {
        service.visit();
        return Response.success();
    }

    @GetMapping("/organization")
    @Operation(summary = "查询本机构看板")
    public Response organization(@RequestParam(value = "days", defaultValue = "7") int days) {
        return Response.success(service.organization(days));
    }

    @GetMapping("/global")
    @Operation(summary = "查询全系统看板")
    public Response global(@RequestParam(value = "days", defaultValue = "7") int days) {
        return Response.success(service.global(days));
    }
}
