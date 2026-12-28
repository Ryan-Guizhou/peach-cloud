package com.peach.auth.qo;

import java.io.Serial;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.PageQuery;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 角色查询参数。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 18:10
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "角色查询参数")
public class RoleQO extends PageQuery implements Serializable {

    @Serial
    private static final long serialVersionUID = -6714438507781425188L;

    @Schema(description = "机构ID")
    private String orgId;

    @Schema(description = "用户账号")
    private String userCode;

    @Schema(description = "角色ID")
    private String roleId;

    @Schema(description = "角色编码")
    private String roleCode;

    @Schema(description = "角色编码或名称关键词")
    @Size(max = 256, message = ValidationMessageKey.KEYWORD_LENGTH)
    private String keyword;

    @Schema(description = "角色名称关键词")
    private String roleName;
}
