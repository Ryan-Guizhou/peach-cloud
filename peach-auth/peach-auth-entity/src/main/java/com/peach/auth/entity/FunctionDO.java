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
 * Function实体。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 17:36
 */
@Data
@Entity
@Table(name = "PEACH_FUNCTION")
@Schema(description = "Function实体")
@EqualsAndHashCode(callSuper = true)
public class FunctionDO extends PeachDO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7397081470749548788L;

    @Id
    @Column(name = "FUNC_ID")
    @Schema(description = "功能ID")
    private String funcId;

    @Column(name = "FUNC_CODE")
    @Schema(description = "功能编码")
    private String funcCode;

    @Column(name = "PARENT_FUNC_CODE")
    @Schema(description = "父功能编码")
    private String parentFuncCode;

    @Column(name = "FUNC_NAME")
    @Schema(description = "功能名称")
    private String funcName;

    @Column(name = "FUNC_DESC")
    @Schema(description = "功能描述")
    private String funcDesc;

    @Column(name = "FUNC_URL")
    @Schema(description = "功能URL")
    private String funcUrl;

    @Column(name = "FUNC_SEQ")
    @Schema(description = "功能序列号")
    private String funcSeq;

    @Column(name = "FUNC_TYPE")
    @Schema(description = "功能类型")
    private String funcType;

    @Column(name = "IS_MENU")
    @Schema(description = "是否菜单")
    private Integer isMenu;

    @Column(name = "IS_AUTHORIZE")
    @Schema(description = "是否访问授权")
    private Integer isAuthorize;


    @Column(name = "IS_DISABLE")
    @Schema(description = "是否禁用")
    private Integer isDisable;

    @Column(name = "IS_DELETE")
    @Schema(description = "是否删除")
    private Integer isDelete;

    @Column(name = "TENANT_ID")
    @Schema(description = "租户ID")
    private String tenantId;


    @Column(name = "PARENT_FUNC_ID")
    @Schema(description = "全局父功能ID")
    private String parentFuncId;

    @Column(name = "FUNC_SCOPE")
    @Schema(description = "功能权限范围")
    private String funcScope;

    @Column(name = "IS_GRANTABLE")
    @Schema(description = "允许租户授权")
    private Integer isGrantable;

    @Column(name = "IS_REQUIRED")
    @Schema(description = "租户必需能力")
    private Integer isRequired;

    @Column(name = "VERSION")
    @Schema(description = "定义版本")
    private Long version;

}
