package com.peach.scheduled.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 调度 Handler 视图对象。
 * 该对象只用于接口响应和页面展示，不参与数据库持久化。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:42
 */
@Data
@Schema(description = "调度 Handler 视图对象")
public class SchedulerHandlerVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7438214618001122320L;

    @Schema(description = "主键")
    private String id;

    @Schema(description = "业务应用名称")
    private String applicationName;

    @Schema(description = "Handler 名称")
    private String handlerName;

    @Schema(description = "Handler 说明")
    private String description;

    @Schema(description = "在线状态")
    private String status;

    @Schema(description = "最近一次上报的业务实例标识")
    private String instanceId;

    @Schema(description = "最近一次心跳时间")
    private LocalDateTime lastHeartbeatTime;

    @Schema(description = "创建时间")
    private LocalDateTime createdTime;

    @Schema(description = "修改时间")
    private LocalDateTime modifyTime;
}
