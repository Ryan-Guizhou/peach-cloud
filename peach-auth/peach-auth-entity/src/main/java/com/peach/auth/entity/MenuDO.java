package com.peach.auth.entity;

import java.io.Serial;

import com.peach.common.PeachDO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.io.Serializable;

/**
 * Menu实体。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 17:36
 */
@Data
@Entity
@Table(name = "PEACH_MENU")
@Schema(description = "Menu实体")
@EqualsAndHashCode(callSuper = true)
public class MenuDO extends PeachDO implements Serializable {

    @Serial
    private static final long serialVersionUID = -8461601607850009256L;

    @Id
    @Column(name = "MENU_ID")
    @Schema(description = "菜单ID")
    private String menuId;

    @Column(name = "MENU_NAME")
    @Schema(description = "菜单名称")
    private String menuName;

    @Column(name = "MENU_CODE")
    @Schema(description = "菜单编码")
    private String menuCode;

    @Column(name = "IS_LEAF")
    @Schema(description = "是否叶子")
    private Integer isLeaf;

    @Column(name = "MENU_URL")
    @Schema(description = "菜单URL")
    private String menuUrl;

    @Column(name = "MENU_PARAM")
    @Schema(description = "菜单参数")
    private String menuParam;

    @Column(name = "PARENT_MENU_ID")
    @Schema(description = "父菜单ID")
    private String parentMenuId;

    @Column(name = "MENU_LEVEL")
    @Schema(description = "菜单级别")
    private String menuLevel;

    @Column(name = "SORT_NO")
    @Schema(description = "显示顺序")
    private Integer sortNo;

    @Column(name = "COLLAPSE_ICON")
    @Schema(description = "折叠图标")
    private String collapseIcon;

    @Column(name = "EXPAND_ICON")
    @Schema(description = "展开图标")
    private String expandIcon;

    @Column(name = "MENU_SEQ")
    @Schema(description = "菜单序列")
    private String menuSeq;

    @Column(name = "OPEN_MODE")
    @Schema(description = "打开方式")
    private String openMode;

    @Column(name = "SUBCOUNT")
    @Schema(description = "子菜单数量")
    private String subcount;

    @Column(name = "FUNC_CODE")
    @Schema(description = "功能编码")
    private String funcCode;



    @Column(name = "IS_DELETE")
    @Schema(description = "是否删除")
    private Integer isDelete;

    @Column(name = "IS_DISABLE")
    @Schema(description = "菜单显示是否禁用")
    private Integer isDisable;

    @Column(name = "IS_SHOW")
    @Schema(description = "是否显示:1显示,0不显示")
    private Integer isShow;

    @Column(name = "SF_BLANK")
    @Schema(description = "是否新页签打开菜单")
    private Integer sfBlank;

    @Column(name = "MENU_ICON")
    @Schema(description = "菜单图标")
    private String menuIcon;

    @Column(name = "TENANT_ID")
    @Schema(description = "租户ID")
    private String tenantId;


    @Column(name = "FUNC_ID")
    @Schema(description = "关联全局功能业务ID")
    private String funcId;

    @Column(name = "VERSION")
    @Schema(description = "定义版本")
    private Long version;

    @Column(name = "GLOBAL_MENU_CODE", insertable = false, updatable = false)
    @Schema(description = "全局菜单唯一编码")
    private String globalMenuCode;
}
