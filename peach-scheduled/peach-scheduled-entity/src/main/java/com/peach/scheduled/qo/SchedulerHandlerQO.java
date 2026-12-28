package com.peach.scheduled.qo;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.PeachEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;

/**
 * Handler 管理查询条件，默认包含在线及离线记录。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/21 22:00
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "调度处理器查询条件，默认包含在线及离线记录")
public class SchedulerHandlerQO extends PeachEntity implements Serializable {

    @Serial
    private static final long serialVersionUID = 6527492871716020979L;

    @Schema(description = "应用名称，精确匹配")
    private String applicationName;
    @Schema(description = "心跳状态")
    private String status;
    @Schema(description = "名称或说明关键字")
    @Size(max = 256, message = ValidationMessageKey.KEYWORD_LENGTH)
    private String keyword;
}
