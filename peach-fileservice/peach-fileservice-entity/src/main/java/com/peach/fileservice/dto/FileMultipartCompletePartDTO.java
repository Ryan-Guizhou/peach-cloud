package com.peach.fileservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Size;
import java.io.Serial;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;
import com.peach.common.constant.ValidationMessageKey;

/**
 * 分片完成信息。
 * 用于分片上传场景的完成阶段，封装单个分片的元数据信息，
 * 包含分片序号（partNumber）和分片ETag标识，供服务端校验并
 * 合并各分片时作为请求参数传递。
 * 主要特性：
 *
 * - 分片序号必须大于0，保证与上传顺序一致
 * - ETag不能为空，用于服务端校验分片完整性
 * - 实现Serializable接口，支持序列化传输
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/19 00:00
 */
@Data
@Schema(description = "分片完成信息")
public class FileMultipartCompletePartDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 2098856165874214615L;

    @Min(value = 1L, message = ValidationMessageKey.FILE_PART)
    @Schema(description = "分片序号", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = ValidationMessageKey.FILE_PART)
    @Max(value = 10000, message = ValidationMessageKey.FILE_PART)
    private Integer partNumber;

    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    @Schema(description = "分片ETag", requiredMode = Schema.RequiredMode.REQUIRED)
    @Size(max = 512, message = ValidationMessageKey.FIELD_LENGTH)
    private String eTag;
}
