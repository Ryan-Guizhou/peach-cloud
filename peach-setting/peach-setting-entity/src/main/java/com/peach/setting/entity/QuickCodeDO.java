package com.peach.setting.entity;

import com.peach.common.PeachDO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 保存全平台业务参数定义、类型约束与公开读取边界。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:32
 */
@Data
@Entity
@Table(name = "PEACH_QUICK_CODE")
@Schema(description = "平台业务参数")
@EqualsAndHashCode(callSuper = true)
public class QuickCodeDO extends PeachDO implements Serializable {

    @Serial
    private static final long serialVersionUID = 633183471649802751L;

    @Id
    @Column(name = "ID")
    @Schema(description = "主键")
    private String id;

    @Column(name = "CODE")
    @Schema(description = "参数编码")
    private String code;

    @Column(name = "NAME")
    @Schema(description = "参数名称")
    private String name;

    @Column(name = "MODULE_CODE")
    @Schema(description = "模块分类")
    private String moduleCode;

    @Column(name = "VALUE_TYPE")
    @Schema(description = "值类型")
    private String valueType;

    @Column(name = "PARAM_VALUE")
    @Schema(description = "参数值")
    private String value;

    @Column(name = "DEFAULT_VALUE")
    @Schema(description = "默认值")
    private String defaultValue;

    @Column(name = "MIN_VALUE")
    @Schema(description = "最小值")
    private BigDecimal minValue;

    @Column(name = "MAX_VALUE")
    @Schema(description = "最大值")
    private BigDecimal maxValue;

    @Column(name = "PUBLIC_FLAG")
    @Schema(description = "公开读取")
    private Integer publicFlag;

    @Column(name = "STATUS")
    @Schema(description = "启用状态")
    private Integer status;

    @Column(name = "IS_DELETE")
    @Schema(description = "是否删除")
    private Integer isDelete;
}
