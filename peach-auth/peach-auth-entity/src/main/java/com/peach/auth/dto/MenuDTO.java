package com.peach.auth.dto;

import java.io.Serial;

import com.peach.common.PeachGroup;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.Serializable;

/**
 * 菜单新增和更新入参，上级菜单与授权标记由调用方按分组提交。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/9 16:45
 */
@Data
@Schema(description = "菜单维护参数")
public class MenuDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = -8288943614511816025L;

    @Schema(description = "菜单ID")
    @NotBlank(message = "Menu id must not be blank", groups = {PeachGroup.UpdateGroup.class})
    private String menuId;

    @Schema(description = "菜单名称")
    @NotBlank(message = "Menu name must not be blank", groups = {PeachGroup.InsertGroup.class})
    @Size(max = 100, message = "Menu name must not exceed 100 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String menuName;

    @Schema(description = "菜单编码")
    @Size(max = 50, message = "Menu code must not exceed 50 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String menuCode;

    @Schema(description = "是否叶子")
    private Integer isLeaf;

    @Schema(description = "菜单URL")
    @Size(max = 255, message = "Menu URL must not exceed 255 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String menuUrl;

    @Schema(description = "菜单参数")
    @Size(max = 255, message = "Menu parameters must not exceed 255 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String menuParam;

    @Schema(description = "父菜单ID")
    @Size(max = 50, message = "Parent menu id must not exceed 50 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String parentMenuId;

    @Schema(description = "菜单级别")
    @Size(max = 20, message = "Menu level must not exceed 20 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String menuLevel;

    @Schema(description = "显示顺序")
    private Integer sortNo;

    @Schema(description = "折叠图标")
    @Size(max = 100, message = "Collapsed icon must not exceed 100 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String collapseIcon;

    @Schema(description = "展开图标")
    @Size(max = 100, message = "Expanded icon must not exceed 100 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String expandIcon;

    @Schema(description = "菜单序列")
    @Size(max = 100, message = "Menu sequence must not exceed 100 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String menuSeq;

    @Schema(description = "打开方式")
    @Size(max = 50, message = "Open mode must not exceed 50 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String openMode;

    @Schema(description = "子菜单数")
    @Size(max = 20, message = "Child menu count must not exceed 20 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String subcount;

    @Schema(description = "功能编码")
    @Size(max = 50, message = "Function code must not exceed 50 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String funcCode;



    @Schema(description = "是否删除")
    private Integer isDelete;

    @Schema(description = "是否禁用")
    private Integer isDisable;

    @Schema(description = "是否显示")
    private Integer isShow;

    @Schema(description = "是否新页签打开")
    private Integer sfBlank;

    @Schema(description = "菜单图标")
    @Size(max = 100, message = "Menu icon must not exceed 100 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String menuIcon;
}
