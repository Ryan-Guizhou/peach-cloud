package com.peach.fileservice.qo;

import java.io.Serial;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.PageQuery;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 云存储实例查询参数。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/7/9 00:01
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "云存储实例查询参数")
public class CloudStorageInstanceQO extends PageQuery implements Serializable {

    @Serial
    private static final long serialVersionUID = -4043078066581200354L;

    @Schema(description = "机构ID")
    private String orgId;

    @Schema(description = "按存储实例名称模糊筛选")
    private String instanceName;

    @Schema(description = "实例名称、存储类型或存储桶关键字")
    @Size(max = 256, message = ValidationMessageKey.KEYWORD_LENGTH)
    private String keyword;

    @Schema(description = "按存储提供方类型筛选")
    private String storeType;

    @Schema(description = "启用状态，1 表示启用，0 表示禁用")
    private Integer enabled;
}
