package com.peach.auth;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.peach.auth.vo.AuthResourceVO;
import com.peach.auth.vo.LoginPermissionSnapshotVO;
import com.peach.auth.vo.MenuVO;
import com.peach.auth.vo.RoleVO;
import com.peach.auth.vo.RouterVO;
import com.peach.auth.vo.UserOrgVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 登录信息。
 * 承载当前用户的基础身份、机构、角色和菜单路由信息，供前端登录后初始化页面使用。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/21 21:42
 */
@Data
@Schema(description = "登录信息")
public class LoginInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 2057344678678871686L;

    @Schema(description = "用户ID")
    private String userId;

    @Schema(description = "用户名称")
    private String userName;

    @Schema(description = "当前机构ID")
    private String orgId;

    @Schema(description = "当前机构编码")
    private String orgCode;

    @Schema(description = "当前机构名称")
    private String orgName;

    @Schema(description = "登录凭证")
    private String token;

    @Schema(description = "单角色已授权默认页面，多角色使用工作台")
    private String defaultRoute;

    @Schema(description = "是否默认密码")
    private Integer isDefaultPwd;

    @Schema(description = "用户机构关系列表")
    @JsonInclude(JsonInclude.Include.ALWAYS)
    private List<UserOrgVO> userOrgList = List.of();

    @Schema(description = "已授权角色列表")
    @JsonInclude(JsonInclude.Include.ALWAYS)
    private List<RoleVO> roleList = List.of();

    @Schema(description = "已授权菜单列表")
    @JsonInclude(JsonInclude.Include.ALWAYS)
    private List<MenuVO> menuList = List.of();

    @Schema(description = "已授权路由列表")
    @JsonInclude(JsonInclude.Include.ALWAYS)
    private List<RouterVO> routerList = List.of();

    @Schema(description = "已授权资源列表")
    @JsonInclude(JsonInclude.Include.ALWAYS)
    private List<AuthResourceVO> resourceList = List.of();

    @Schema(description = "已授权权限编码列表")
    @JsonInclude(JsonInclude.Include.ALWAYS)
    private List<String> permissionList = List.of();

    @Schema(description = "结构化权限快照")
    private LoginPermissionSnapshotVO permissionSnapshot;
}
