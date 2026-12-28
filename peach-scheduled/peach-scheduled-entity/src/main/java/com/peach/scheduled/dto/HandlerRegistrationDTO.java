package com.peach.scheduled.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import com.peach.common.constant.ValidationMessageKey;

/**
 * 业务服务调度 Handler 注册请求。
 * 业务服务启动和心跳阶段通过内部接口上报当前实例支持的 Handler 列表，
 * 调度中心刷新能力心跳，并为首次发现的应用与 Handler 自动登记未启用的默认任务。
 * 重复上报不覆盖任务管理端配置，也不替代服务发现。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:42
 */
@Data
@Schema(description = "业务服务调度 Handler 注册请求")
public class HandlerRegistrationDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 4545540714613220605L;

    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    @Size(max = 128, message = ValidationMessageKey.FIELD_LENGTH)
    @Schema(description = "业务应用名称")
    private String applicationName;

    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    @Size(max = 160, message = ValidationMessageKey.FIELD_LENGTH)
    @Schema(description = "当前业务服务实例标识")
    private String instanceId;

    @Valid
    @NotEmpty(message = ValidationMessageKey.FIELD_REQUIRED)
    @Schema(description = "当前实例支持的 Handler 列表")
    private List<Item> handlers = new ArrayList<Item>();

    /**
     * 单个 Handler 注册项。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/3/20 16:58
     */
    @Data
    @Schema(description = "单个 Handler 注册项")
    public static class Item {
        @Schema(description = "首次任务定义，省略时只维护处理器心跳")
        @Valid
        private SchedulerJobSaveDTO task;

        @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
        @Size(max = 128, message = ValidationMessageKey.FIELD_LENGTH)
        @Schema(description = "Handler 名称")
        private String handlerName;

        @Size(max = 500, message = ValidationMessageKey.FIELD_LENGTH)
        @Schema(description = "Handler 说明")
        private String description;
    }
}
