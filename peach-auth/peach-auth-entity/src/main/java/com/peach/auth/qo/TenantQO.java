package com.peach.auth.qo;

import com.peach.auth.common.enums.TenantStatusEnum;
import com.peach.common.PeachEntity;
import com.peach.common.annoation.EnumValid;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * 租户分页查询条件；状态由调用方筛选，不在这里写入租户数据。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/21 18:00
 */
@Data
@Schema(description = "租户查询条件")
@EqualsAndHashCode(callSuper = true)
public class TenantQO extends PeachEntity implements Serializable {

    @Serial
    private static final long serialVersionUID = 2847193650284719365L;

    @Schema(description = "租户编码或名称关键词")
    @Size(max = 128, message = "Keyword must not exceed 128 characters")
    private String keyword;

    @Schema(description = "租户状态")
    @NotBlank(message = "Status must not be blank")
    @EnumValid(enumClass = TenantStatusEnum.class, message = "Status must be PENDING, ACTIVE, SUSPENDED, or CLOSED")
    private String status;

    @Schema(description = "租户类型")
    @Size(max = 32, message = "Tenant type must not exceed 32 characters")
    private String tenantType;
    @JsonIgnore
    @Schema(description = "服务端限定的平台可管理租户集合")
    private List<String> managedTenantIds;
}
