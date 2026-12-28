package com.peach.auth.dto;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import com.peach.common.constant.ValidationMessageKey;

/**
 * 用户角色绑定参数。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/27 11:10
 */
@Data
@Schema(description = "用户角色绑定参数")
public class UserRoleAuthDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 4829103748291038472L;

    @Schema(description = "机构ID")
    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    private String orgId;

    @Schema(description = "用户账号")
    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    private String userCode;

    @Schema(description = "角色编码列表")
    private List<String> roleCodeList;
}
