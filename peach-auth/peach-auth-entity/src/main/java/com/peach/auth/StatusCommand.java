package com.peach.auth;

import com.peach.auth.common.enums.TenantStatusEnum;
import com.peach.common.annoation.EnumValid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
     * 租户管理。
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/11/21 18:00
     */
@Data
public class StatusCommand implements Serializable {

    @Serial
    private static final long serialVersionUID = 344022719361713590L;

    @NotBlank(message = "id 不能为空")
    @Size(max = 36, message = "id 长度不能超过 36 个字符")
    private String id;

    @NotNull(message = "version 不能为空")
    @PositiveOrZero(message = "version 必须大于或等于 0")
    private Long version;

    @NotBlank(message = "status 不能为空")
    @EnumValid(enumClass = TenantStatusEnum.class,message = "status 只能为 PENDING、ACTIVE、SUSPENDED 或 CLOSED")
    private String status;
}
