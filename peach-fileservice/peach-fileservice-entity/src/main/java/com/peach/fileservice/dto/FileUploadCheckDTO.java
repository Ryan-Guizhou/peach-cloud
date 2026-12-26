package com.peach.fileservice.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.io.Serial;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 文件上传预检查参数。
 * <p>用于文件上传前的校验与秒传检测，包含文件SHA256、MD5、大小、名称等核心信息，
 * 支持根据摘要判断文件是否已存在以实现秒传，同时携带业务类型、业务ID、存储提供方等
 * 业务关联信息，便于对文件合法性与存储策略进行预验证。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/19
 */
@Data
@Schema(description = "文件上传预检查参数")
public class FileUploadCheckDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = -7208445276532057631L;

    @NotBlank(message = "validation.field.required")
    @Schema(description = "文件sha256", requiredMode = Schema.RequiredMode.REQUIRED)
    @Pattern(regexp = "[a-fA-F0-9]{64}", message = "validation.file.digest")
    private String sha256;

    @Schema(description = "文件md5")
    @Pattern(regexp = "(?:[a-fA-F0-9]{32})?", message = "validation.file.digest")
    private String md5;

    @NotNull(message = "validation.field.required")
    @Min(value = 1L, message = "validation.file.size")
    @Schema(description = "文件大小", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long fileSize;

    @NotBlank(message = "validation.field.required")
    @Schema(description = "文件名", requiredMode = Schema.RequiredMode.REQUIRED)
    @Size(max = 255, message = "validation.field.length")
    private String fileName;

    @Schema(description = "显示文件名")
    @Size(max = 255, message = "validation.field.length")
    private String displayName;

    @Schema(description = "内容类型")
    @Size(max = 128, message = "validation.field.length")
    private String contentType;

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

    @Schema(description = "备注")
    @Size(max = 500, message = "validation.field.length")
    private String remark;

    @Schema(description = "指定存储提供方")
    @Size(max = 64, message = "validation.field.length")
    private String storageProvider;
}
