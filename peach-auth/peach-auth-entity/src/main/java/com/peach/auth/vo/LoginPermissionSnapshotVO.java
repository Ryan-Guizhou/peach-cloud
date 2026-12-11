package com.peach.auth.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 登录权限快照，承载后端统一装配的角色、菜单、路由和资源结果。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 20:00
 */
@Data
@Schema(description = "登录权限快照")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LoginPermissionSnapshotVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 2418093756241809375L;

    @Schema(description = "已授权角色列表")
    private List<RoleVO> roleList = List.of();

    @Schema(description = "已授权菜单列表")
    private List<MenuVO> menuList = List.of();

    @Schema(description = "已授权路由列表")
    private List<RouterVO> routerList = List.of();

    @Schema(description = "已授权资源列表")
    private List<AuthResourceVO> resourceList = List.of();

    @Schema(description = "按钮和 API 权限编码")
    private List<String> permissionList = List.of();

    @Schema(description = "API 资源编码")
    private List<String> apiResourceCodes = List.of();

    @Schema(description = "BUTTON 资源编码")
    private List<String> buttonResourceCodes = List.of();
}
