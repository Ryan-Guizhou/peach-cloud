package com.peach.auth.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 角色工作区的完整授权快照；界面筛选不截断快照数据。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 21:00
 */
@Data
@Schema(description = "角色工作区快照")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RoleWorkspaceVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 6547382910654738291L;

    @Schema(description = "当前角色")
    private RoleVO role;

    @Schema(description = "可授权功能")
    private List<FunctionVO> functions;

    @Schema(description = "可授权资源")
    private List<ResourceVO> resources;

    @Schema(description = "已授权功能编码")
    private List<String> funcCodes;

    @Schema(description = "已授权资源")
    private List<AuthResourceVO> resourceGrants;

    @Schema(description = "可分配菜单")
    private List<MenuVO> menus;

    @Schema(description = "授权修订号")
    private String revision;
}
