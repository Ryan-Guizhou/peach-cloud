package com.peach.fileservice.vo;

import java.io.Serial;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 云存储浏览节点。
 *
 * 用于表示云存储目录浏览时返回的文件或目录节点信息，
 * 支持对象存储以及文件系统类型存储的统一展示。
 *
 *
 * 例如：
 * OSS、OBS、COS、S3 等对象存储中的 Object，
 * 以及 NAS 等文件系统中的文件和目录。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/7/9 00:00
 */
@Data
@Schema(description = "云存储浏览节点")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CloudStorageObjectNodeVO implements Serializable {

    @Serial
    private static final long serialVersionUID = -1917006774830320038L;

    @Schema(description = "文件或目录名称，不含路径")
    private String name;

    @Schema(description = "相对当前浏览目录的路径")
    private String path;

    @Schema(description = "对象在存储桶内的完整键")
    private String objectKey;

    @Schema(description = "是否为目录，false 表示文件")
    private Boolean directory;

    @Schema(description = "文件字节数，目录可为空")
    private Long size;

    @Schema(description = "存储提供方返回的实体标签")
    private String etag;

    @Schema(description = "文件或对象最后修改时间")
    private String lastModified;

    @Schema(description = "文件的 MIME 类型")
    private String contentType;
}
