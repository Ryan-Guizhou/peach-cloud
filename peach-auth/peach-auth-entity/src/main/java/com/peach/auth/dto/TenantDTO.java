package com.peach.auth.dto;

import com.peach.auth.group.TenantGroup;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 租户新增和更新入参；主键与版本只在更新时必填，审计字段由服务端写入。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/21 18:00
 */
@Data
@Schema(description = "租户维护参数")
public class TenantDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7391846205739184620L;

    @Schema(description = "主键ID")
    @NotBlank(message = "Tenant id must not be blank", groups = TenantGroup.UpdateGroup.class)
    @Size(max = 36, message = "Tenant id must not exceed 36 characters", groups = TenantGroup.UpdateGroup.class)
    private String id;

    @Schema(description = "版本号")
    @NotNull(message = "Version must not be null", groups = TenantGroup.UpdateGroup.class)
    @PositiveOrZero(message = "Version must be zero or positive", groups = TenantGroup.UpdateGroup.class)
    private Long version;

    @Schema(description = "租户编码")
    @NotBlank(message = "Tenant code must not be blank")
    @Size(max = 128, message = "Tenant code must not exceed 128 characters")
    private String tenantCode;

    @Schema(description = "租户名称")
    @NotBlank(message = "Tenant name must not be blank")
    @Size(max = 128, message = "Tenant name must not exceed 128 characters")
    private String tenantName;

    @Schema(description = "租户类型")
    @NotBlank(message = "Tenant type must not be blank")
    @Size(max = 32, message = "Tenant type must not exceed 32 characters")
    private String tenantType;

    @Schema(description = "机构模式，仅创建时指定：NONE、FLAT、TREE")
    @Size(max = 16, message = "Organization mode must not exceed 16 characters")
    private String orgMode;

    @Schema(description = "初始管理员已有全局登录账号，仅新增时填写，管理员本人登录后接受邀请")
    @NotBlank(message = "Initial administrator account is required", groups = TenantGroup.InsertGroup.class)
    @Size(max = 32, message = "Administrator account is too long")
    private String ownerUserCode;

    @Schema(description = "新管理员账号的激活邮箱；已有账号不覆盖原联系方式")
    @Email(message = "Owner email is invalid")
    @Size(max = 128, message = "Owner email is too long")
    private String ownerEmail;

    @Schema(description = "租户说明")
    @Size(max = 500, message = "Description must not exceed 500 characters")
    private String description;

    @Schema(description = "联系人")
    @Size(max = 64, message = "Contact name must not exceed 64 characters")
    private String contactName;

    @Schema(description = "联系电话")
    @Size(max = 32, message = "Contact phone must not exceed 32 characters")
    private String contactPhone;

    @Schema(description = "联系邮箱")
    @Email(message = "Contact email format is invalid")
    @Size(max = 128, message = "Contact email must not exceed 128 characters")
    private String contactEmail;
}
