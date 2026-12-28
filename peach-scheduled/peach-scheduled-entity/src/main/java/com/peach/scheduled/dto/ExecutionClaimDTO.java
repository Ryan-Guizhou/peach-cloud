package com.peach.scheduled.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import com.peach.common.constant.ValidationMessageKey;

/**
 * 调度执行实例租约抢占请求。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:42
 */
@Data
@Schema(description = "调度执行实例租约抢占请求")
public class ExecutionClaimDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7226638043390910679L;

    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    @Size(max = 160, message = ValidationMessageKey.FIELD_LENGTH)
    @Schema(description = "执行器实例唯一标识")
    private String executorInstance;
}
