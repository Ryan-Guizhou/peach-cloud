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
 * Role实体。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 17:36
 */
@Data
@Entity
@Table(name = "PEACH_ROLE")
@Schema(description = "Role实体")
@EqualsAndHashCode(callSuper = true)
public class RoleDO extends PeachDO implements Serializable {

    @Column(name = "START_TIME")
    @Schema(description = "角色生效时间")
    private String startTime;

    @Column(name = "END_TIME")
    @Schema(description = "角色失效时间")
    private String endTime;

    @Serial
    private static final long serialVersionUID = 8302878478265634970L;

    @Id
    @Column(name = "ROLE_ID")
    @Schema(description = "角色ID")
    private String roleId;

    @Column(name = "TENANT_ID")
    @Schema(description = "租户ID")
    private String tenantId;

    @Column(name = "ORG_ID")
    @Schema(description = "机构ID")
    private String orgId;

    @Column(name = "ROLE_CODE")
    @Schema(description = "角色编码")
    private String roleCode;


    @Column(name = "ROLE_NAME")
    @Schema(description = "角色名称")
    private String roleName;

    @Column(name = "ROLE_DESC")
    @Schema(description = "角色描述")
    private String roleDesc;

    @Column(name = "ROLE_SCOPE")
    @Schema(description = "角色范围")
    private String roleScope;

    @Column(name = "ROLE_TYPE")
    @Schema(description = "角色类型")
    private String roleType;

    @Column(name = "IS_DELETE")
    @Schema(description = "是否删除")
    private Integer isDelete;

    @Column(name = "SKIP_URL")
    @Schema(description = "角色登陆跳转")
    private String skipUrl;

    @Column(name = "AUTH_DOMAIN", insertable = false, updatable = false)
    @Schema(description = "权限域")
    private String authDomain;

    @Column(name = "DOMAIN_KEY", insertable = false, updatable = false)
    @Schema(description = "权限域索引键")
    private String domainKey;

    @Column(name = "STATUS")
    @Schema(description = "有效状态")
    private String status;

    @Column(name = "VERSION")
    @Schema(description = "授权版本")
    private Long version;

    @Column(name = "ROLE_KEY")
    @Schema(description = "内置角色稳定标识")
    private String roleKey;

}
