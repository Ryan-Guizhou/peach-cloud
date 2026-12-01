package com.peach.auth.dto;

import java.io.Serial;

import com.peach.common.PeachGroup;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.Serializable;

/**
 * 用户DTO。
 * <p>用于用户基础信息维护和机构关系绑定，不包含登录态和权限结果。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/9 16:45
 */
@Data
@Schema(description = "用户DTO")
public class UserDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 6145123868518262742L;

    @Schema(description = "用户ID")
    @NotBlank(message = "User id must not be blank", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String userId;

    @Schema(description = "用户账号")
    @NotBlank(message = "User account must not be blank", groups = {PeachGroup.InsertGroup.class})
    @Size(min = 4, max = 50, message = "User account length must be 4-50 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String userCode;

    @Schema(description = "用户密码")
    @NotBlank(message = "User password must not be blank", groups = {PeachGroup.InsertGroup.class})
    @Size(min = 6, max = 64, message = "User password length must be 6-64 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String password;

    @Schema(description = "用户名称")
    @NotBlank(message = "User name must not be blank", groups = {PeachGroup.InsertGroup.class})
    @Size(min = 1, max = 50, message = "User name length must be 1-50 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String userName;

    @Schema(description = "身份证号")
    @Size(max = 20, message = "Identity number must not exceed 20 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String identityCode;

    @Schema(description = "密码失效日期")
    @Size(max = 20, message = "Password expiry must not exceed 20 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String invlidate;

    @Schema(description = "认证方式")
    @Size(max = 20, message = "Authentication mode must not exceed 20 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String authMode;

    @Schema(description = "状态")
    @Size(max = 20, message = "Status must not exceed 20 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String status;

    @Schema(description = "解锁时间")
    @Size(max = 20, message = "Unlock time must not exceed 20 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String unlockTime;

    @Schema(description = "菜单风格")
    @Size(max = 20, message = "Menu style must not exceed 20 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String menuStyle;

    @Schema(description = "菜单角色")
    @Size(max = 20, message = "Menu role must not exceed 20 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String menuRole;

    @Schema(description = "最近登录时间")
    @Size(max = 20, message = "Last login time must not exceed 20 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String lastestLogin;

    @Schema(description = "密码错误次数")
    @Size(max = 20, message = "Password failure count must not exceed 20 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String errorCount;

    @Schema(description = "有效期开始")
    @Size(max = 20, message = "Valid-from must not exceed 20 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String startDate;

    @Schema(description = "有效期结束")
    @Size(max = 20, message = "Valid-to must not exceed 20 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String endDate;

    @Schema(description = "手机号")
    @Size(max = 20, message = "Mobile number must not exceed 20 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String mobilePhone;

    @Schema(description = "邮箱")
    @Size(max = 100, message = "Email must not exceed 100 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String email;

    @Schema(description = "默认租户ID")
    @Size(max = 32, message = "Default tenant id must not exceed 32 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String defaultTenantId;

    @Schema(description = "默认机构ID")
    @Size(max = 32, message = "Default organization id must not exceed 32 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String defaultOrgId;

    @Schema(description = "是否删除")
    private Integer isDelete;

    @Schema(description = "是否修改密码")
    private Integer isModify;

    @Schema(description = "密码修改时间")
    @Size(max = 20, message = "Password change time must not exceed 20 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String passwdModifyTime;
}
