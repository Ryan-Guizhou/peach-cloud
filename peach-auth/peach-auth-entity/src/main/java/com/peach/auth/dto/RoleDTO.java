package com.peach.auth.dto;

import java.io.Serial;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.PeachGroup;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.Serializable;

/**
 * 用于角色的新增、修改和授权，按机构隔离。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/9 16:45
 */
@Data
@Schema(description = "角色维护参数")
public class RoleDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7399713680052821739L;

    @Schema(description = "角色ID")
    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED, groups = {PeachGroup.UpdateGroup.class})
    private String roleId;

    @Schema(description = "机构ID")
    private String orgId;

    @Schema(description = "角色编码")
    @Size(max = 20, message = ValidationMessageKey.FIELD_LENGTH, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String roleCode;

    @Schema(description = "角色名称")
    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED, groups = {PeachGroup.InsertGroup.class})
    @Size(max = 64, message = ValidationMessageKey.FIELD_LENGTH, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String roleName;

    @Schema(description = "角色描述")
    @Size(max = 64, message = ValidationMessageKey.FIELD_LENGTH, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String roleDesc;

    @Schema(description = "角色范围")
    @Size(max = 20, message = ValidationMessageKey.FIELD_LENGTH, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String roleScope;

    @Schema(description = "角色类型")
    @Size(max = 20, message = ValidationMessageKey.FIELD_LENGTH, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String roleType;

    @Schema(description = "是否删除")
    private Integer isDelete;

    @Schema(description = "角色登录跳转")
    @Size(max = 100, message = ValidationMessageKey.FIELD_LENGTH, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String skipUrl;

}
