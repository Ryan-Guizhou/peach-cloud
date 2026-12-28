package com.peach.fileservice.vo;

import java.io.Serial;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 云存储上传结果。
 *
 * 用于返回文件上传完成后的存储信息，
 * 包括存储提供方、存储桶、对象路径、文件大小以及访问地址等信息。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/7/9 00:00
 */
@Data
@Schema(description = "云存储上传结果")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CloudStorageUploadVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 4304740160360999588L;

    @Schema(description = "保存文件的存储提供方名称")
    private String providerName;

    @Schema(description = "文件所在存储桶")
    private String bucketName;

    @Schema(description = "文件在存储桶内的对象键")
    private String objectKey;

    @Schema(description = "已上传文件的字节数")
    private Long size;

    @Schema(description = "按存储配置生成的文件访问地址")
    private String url;
}
