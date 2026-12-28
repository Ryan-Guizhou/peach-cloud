package com.peach.setting.qo;

import java.io.Serial;

import com.peach.common.PageQuery;
import com.peach.common.constant.ValidationMessageKey;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import jakarta.validation.constraints.Size;
import java.io.Serializable;

/**
 * 多语言消息查询对象。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 20:40
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "多语言消息查询对象")
public class MulitMessageQO extends PageQuery implements Serializable {

    @Serial
    private static final long serialVersionUID = -6189454104208896201L;

    @Schema(description = "机构ID")
    private String orgId;

    @Schema(description = "主键ID")
    private String id;

    @Schema(description = "消息Key")
    private String messageKey;

    @Schema(description = "消息键或文案内容关键词")
    @Size(max = 256, message = ValidationMessageKey.KEYWORD_LENGTH)
    private String keyword;

    @Schema(description = "语言区域")
    private String locale;

    @Schema(description = "模块编码")
    private String moduleCode;

    @Schema(description = "消息类型")
    private String messageType;

    @Schema(description = "使用范围")
    private String usageScope;

    @Schema(description = "状态")
    private Integer status;
}
