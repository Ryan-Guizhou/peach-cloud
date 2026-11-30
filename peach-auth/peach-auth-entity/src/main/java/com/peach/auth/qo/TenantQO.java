package com.peach.auth.qo;
import com.peach.auth.common.enums.TenantStatusEnum;
import com.peach.common.PeachEntity;
import com.peach.common.annoation.EnumValid;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
/**
 * 租户管理。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/21 18:00
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class TenantQO extends PeachEntity {

    @Size(max = 128)
    private String keyword;

    @NotBlank(message = "status不能为空")
    @EnumValid(enumClass = TenantStatusEnum.class,message = "status 只能为 PENDING、ACTIVE、SUSPENDED 或 CLOSED")
    private String status;

    @Size(max = 32)
    private String tenantType;
}
