package com.peach.fileservice.dto;

import jakarta.validation.constraints.Size;
import java.io.Serial;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;

/**
 * 外部文件上传参数。
 * <p>外部调用方不需要提交摘要；摘要由文件服务根据 multipart 内容计算。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
@Data
@Schema(description = "外部文件上传参数")
public class FileExternalUploadDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1758052528016184951L;

    @NotBlank(message = "validation.field.required")
    @Schema(description = "业务类型", requiredMode = Schema.RequiredMode.REQUIRED)
    @Size(max = 32, message = "validation.field.length")
    private String bizType;

    @Schema(description = "业务ID")
    @Size(max = 64, message = "validation.field.length")
    private String bizId;

    @Schema(description = "业务标签")
    @Size(max = 64, message = "validation.field.length")
    private String bizTag;

    @Schema(description = "显示文件名")
    @Size(max = 255, message = "validation.field.length")
    private String displayName;

    @Schema(description = "内容类型")
    @Size(max = 128, message = "validation.field.length")
    private String contentType;

    @Schema(description = "备注")
    @Size(max = 500, message = "validation.field.length")
    private String remark;

    @Schema(description = "指定存储提供方")
    @Size(max = 64, message = "validation.field.length")
    private String storageProvider;
}
