package com.peach.fileservice.vo;

import java.io.Serial;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 云存储浏览器分页结果。
 * 用于展示云存储桶内文件和目录的层级浏览视图，支持分页和目录折叠
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
@Data
@Schema(description = "云存储浏览器分页结果")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CloudStorageObjectPageVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7203914688378571066L;

    @Schema(description = "当前浏览的存储实例标识")
    private String instanceId;

    @Schema(description = "当前实例使用的存储桶")
    private String bucketName;

    @Schema(description = "限定浏览范围的逻辑前缀")
    private String prefix;

    @Schema(description = "当前浏览的目录路径")
    private String path;

    @Schema(description = "是否仍有下一页")
    private Boolean truncated;

    @Schema(description = "继续列举对象时使用的分页令牌")
    private String nextContinuationToken;

    @Schema(description = "当前页的公共目录前缀")
    private List<String> commonPrefixes = new ArrayList<String>();

    @Schema(description = "当前页的文件和目录节点")
    private List<CloudStorageObjectNodeVO> items = new ArrayList<CloudStorageObjectNodeVO>();
}
