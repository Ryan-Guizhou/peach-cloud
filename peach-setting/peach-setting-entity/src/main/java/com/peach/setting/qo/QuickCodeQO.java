package com.peach.setting.qo;

import com.peach.common.PageQuery;
import com.peach.common.constant.ValidationMessageKey;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import jakarta.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;

/**
 * 按模块和关键词检索全平台业务参数。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:32
 */
@Data
@Schema(description = "业务参数查询条件")
@EqualsAndHashCode(callSuper = true)
public class QuickCodeQO extends PageQuery implements Serializable {

    @Serial
    private static final long serialVersionUID = 916134612649802791L;

    @Schema(description = "编码或名称关键词")
    @Size(max = 256, message = ValidationMessageKey.KEYWORD_LENGTH)
    private String keyword;

    @Schema(description = "模块分类")
    private String moduleCode;
}
