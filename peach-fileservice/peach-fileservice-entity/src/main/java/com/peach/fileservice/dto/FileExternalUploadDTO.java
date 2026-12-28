package com.peach.fileservice.dto;

import jakarta.validation.constraints.Size;
import java.io.Serial;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;
import com.peach.common.constant.ValidationMessageKey;

/**
 * 外部文件上传参数。
 * 外部调用方不需要提交摘要；摘要由文件服务根据 multipart 内容计算。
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

    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    @Schema(description = "业务类型", requiredMode = Schema.RequiredMode.REQUIRED)
    @Size(max = 32, message = ValidationMessageKey.FIELD_LENGTH)
    private String bizType;

    @Schema(description = "业务ID")
    @Size(max = 64, message = ValidationMessageKey.FIELD_LENGTH)
    private String bizId;

    @Schema(description = "业务标签")
    @Size(max = 64, message = ValidationMessageKey.FIELD_LENGTH)
    private String bizTag;

    @Schema(description = "显示文件名")
    @Size(max = 255, message = ValidationMessageKey.FIELD_LENGTH)
    private String displayName;

    @Schema(description = "内容类型")
    @Size(max = 128, message = ValidationMessageKey.FIELD_LENGTH)
    private String contentType;

    @Schema(description = "备注")
    @Size(max = 500, message = ValidationMessageKey.FIELD_LENGTH)
    private String remark;

    @Schema(description = "指定存储提供方")
    @Size(max = 64, message = ValidationMessageKey.FIELD_LENGTH)
    private String storageProvider;
}
