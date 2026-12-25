package com.peach.setting.entity;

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
 * 值集配置。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 20:30
 */
@Data
@Entity
@Table(name = "PEACH_VALUE_SET")
@Schema(description = "值集配置")
@EqualsAndHashCode(callSuper = true)
public class ValueSetDO extends PeachDO implements Serializable {

    @Column(name = "IS_DELETE")
    @Schema(description = "是否删除")
    private Integer isDelete = 0;

    @Serial
    private static final long serialVersionUID = 4948885074393894847L;

    @Id
    @Column(name = "ID")
    @Schema(description = "主键ID")
    private String id;

    @Column(name = "VALUE_SET_CODE")
    @Schema(description = "值集编码")
    private String valueSetCode;

    @Column(name = "ORG_ID")
    @Schema(description = "机构ID")
    private String orgId;

    @Column(name = "VALUE_SET_NAME")
    @Schema(description = "值集名称")
    private String valueSetName;

    @Column(name = "MODULE_CODE")
    @Schema(description = "模块编码")
    private String moduleCode;

    @Column(name = "SOURCE_TYPE")
    @Schema(description = "来源类型")
    private String sourceType;

    @Column(name = "SOURCE_CODE")
    @Schema(description = "引用字典编码或受控动态来源")
    private String sourceCode;

    @Column(name = "DESCRIPTION")
    @Schema(description = "描述")
    private String description;

    @Column(name = "STATUS")
    @Schema(description = "状态")
    private Integer status;

}

