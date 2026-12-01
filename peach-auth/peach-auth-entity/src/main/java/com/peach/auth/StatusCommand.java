package com.peach.auth;

import com.peach.auth.common.enums.TenantStatusEnum;
import com.peach.common.annoation.EnumValid;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 变更租户状态的命令；版本号用于拒绝覆盖他人已提交的状态。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/21 18:00
 */
@Data
@Schema(description = "租户状态变更")
public class StatusCommand implements Serializable {

    @Serial
    private static final long serialVersionUID = 344022719361713590L;

    @Schema(description = "租户主键")
    @NotBlank(message = "Id must not be blank")
    @Size(max = 36, message = "Id must not exceed 36 characters")
    private String id;

    @Schema(description = "版本号")
    @NotNull(message = "Version must not be null")
    @PositiveOrZero(message = "Version must be zero or positive")
    private Long version;

    @Schema(description = "目标状态")
    @NotBlank(message = "Status must not be blank")
    @EnumValid(enumClass = TenantStatusEnum.class, message = "Status must be PENDING, ACTIVE, SUSPENDED, or CLOSED")
    private String status;
}
