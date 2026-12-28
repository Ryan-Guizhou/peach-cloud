package com.peach.fileservice.qo;

import java.io.Serial;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.PageQuery;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 文件查询参数。
 * 用于文件信息的条件查询，支持按业务类型、业务ID、业务标签、
 * 文件状态等维度进行筛选，同时包含逻辑删除标记以支持软删除查询。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/19 00:00
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "文件查询参数")
public class FileQueryQO extends PageQuery implements Serializable {

    @Serial
    private static final long serialVersionUID = 8962819040298914048L;

    @Schema(description = "业务类型")
    private String bizType;

    @Schema(description = "文件名或展示名称关键词")
    @Size(max = 256, message = ValidationMessageKey.KEYWORD_LENGTH)
    private String keyword;

    @Schema(description = "机构ID")
    private String orgId;

    @Schema(description = "业务ID")
    private String bizId;

    @Schema(description = "业务标签")
    private String bizTag;

    @Schema(description = "文件状态")
    private String fileStatus;

    @Schema(description = "逻辑删除标记")
    private Integer isDelete;
}
