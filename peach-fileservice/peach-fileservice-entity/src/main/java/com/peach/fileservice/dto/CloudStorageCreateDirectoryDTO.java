package com.peach.fileservice.dto;

import java.io.Serial;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;
import com.peach.common.constant.ValidationMessageKey;

/**
 * 云存储是否路径参数。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/7/9 00:01
 */
@Data
@Schema(description = "云存储是否路径参数")
public class CloudStorageCreateDirectoryDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7928577434272310995L;

    @Schema(description = "路径", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    private String path;
}
