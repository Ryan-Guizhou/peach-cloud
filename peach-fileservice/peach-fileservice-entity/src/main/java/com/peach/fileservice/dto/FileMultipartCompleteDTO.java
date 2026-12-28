package com.peach.fileservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.Serial;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.io.Serializable;
import java.util.List;
import com.peach.common.constant.ValidationMessageKey;

/**
 * 分片上传完成参数。
 * 用于文件分片上传完成后的合并确认，包含上传会话ID及各分片的完成信息
 * （分片序号与ETag），服务端据此校验并合并所有已上传的分片，最终生成完整文件。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/19 00:00
 */
@Data
@Schema(description = "分片上传完成参数")
public class FileMultipartCompleteDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = -675827882409597485L;

    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    @Schema(description = "上传会话ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @Size(max = 64, message = ValidationMessageKey.FIELD_LENGTH)
    private String sessionId;

    @Valid
    @NotEmpty(message = ValidationMessageKey.FIELD_REQUIRED)
    @Schema(description = "分片完成列表", requiredMode = Schema.RequiredMode.REQUIRED)
    @Size(max = 10000, message = ValidationMessageKey.FILE_PART)
    private List<@NotNull(message = ValidationMessageKey.FILE_PART) FileMultipartCompletePartDTO> parts;
}
