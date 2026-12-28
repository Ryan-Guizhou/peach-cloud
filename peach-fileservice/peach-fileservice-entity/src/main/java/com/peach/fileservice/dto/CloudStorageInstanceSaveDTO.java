package com.peach.fileservice.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Size;
import java.io.Serial;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.PeachGroup;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;

/**
 * 云存储实例保存接口参数。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/7/9 00:01
 */
@Data
@Schema(description = "云存储实例保存接口参数")
public class CloudStorageInstanceSaveDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 8565509510666963957L;

    @Schema(description = "存储实例ID")
    @NotBlank(groups = PeachGroup.UpdateGroup.class, message = ValidationMessageKey.FIELD_REQUIRED)
    @Size(max = 64, message = ValidationMessageKey.FIELD_LENGTH, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String instanceId;

    @Schema(description = "存储实例名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    @Size(max = 128, message = ValidationMessageKey.FIELD_LENGTH, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String instanceName;

    @Schema(description = "存储类型", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    @Size(max = 32, message = ValidationMessageKey.FIELD_LENGTH, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String storeType;

    @Schema(description = "访问节点地址")
    @Size(max = 512, message = ValidationMessageKey.FIELD_LENGTH, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String endpoint;

    @Schema(description = "区域")
    @Size(max = 64, message = ValidationMessageKey.FIELD_LENGTH, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String region;

    @Schema(description = "存储桶名称")
    @Size(max = 128, message = ValidationMessageKey.FIELD_LENGTH, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String bucketName;

    @Schema(description = "逻辑路径前缀")
    @Size(max = 512, message = ValidationMessageKey.FIELD_LENGTH, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String prefix;

    @Schema(description = "访问密钥")
    @Size(max = 256, message = ValidationMessageKey.FIELD_LENGTH, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String accessKey;

    @Schema(description = "加密后的私密密钥")
    private String secretKey;

    @Schema(description = "本地存储或NAS存储根路径")
    @Size(max = 512, message = ValidationMessageKey.FIELD_LENGTH, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String rootPath;

    @Schema(description = "公共访问域名")
    @Size(max = 512, message = ValidationMessageKey.FIELD_LENGTH, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String domain;

    @Schema(description = "是否启用Path Style访问，0否1是")
    @Min(value = 0, message = ValidationMessageKey.FLAG, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    @Max(value = 1, message = ValidationMessageKey.FLAG, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private Integer pathStyleAccess;

    @Schema(description = "是否允许公共读取，0否1是")
    @Min(value = 0, message = ValidationMessageKey.FLAG, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    @Max(value = 1, message = ValidationMessageKey.FLAG, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private Integer publicRead;

    @Schema(description = "服务商扩展配置JSON")
    @Size(max = 16384, message = ValidationMessageKey.FIELD_LENGTH, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String extraJson;

    @Schema(description = "是否启用，0禁用1启用")
    @Min(value = 0, message = ValidationMessageKey.FLAG, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    @Max(value = 1, message = ValidationMessageKey.FLAG, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private Integer enabled;

    @Schema(description = "是否内置，0否1是")
    private Integer builtIn;

    @Schema(description = "备注")
    @Size(max = 512, message = ValidationMessageKey.FIELD_LENGTH, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String remark;
}
