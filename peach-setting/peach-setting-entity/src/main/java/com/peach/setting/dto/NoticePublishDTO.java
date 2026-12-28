package com.peach.setting.dto;

import com.peach.common.PeachGroup;
import com.peach.common.constant.ValidationMessageKey;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 公告发布与受众选择命令，受众范围由服务端再校验授权。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 21:50
 */
@Data
@Schema(description = "公告发布与受众选择命令")
public class NoticePublishDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 3649848894302126986L;

    @Schema(description = "通知ID")
    @NotBlank(groups = {PeachGroup.InsertGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String id;

    @Schema(description = "接收人ID列表")
    private List<String> receiverIdList;

    @Schema(description = "受众类型：ALL_ORGS、ORGS、ROLES")
    @NotBlank(groups = PeachGroup.InsertGroup.class, message = ValidationMessageKey.FIELD_REQUIRED)
    @Pattern(regexp = "ALL_ORGS|ORGS|ROLES", groups = PeachGroup.InsertGroup.class,
            message = ValidationMessageKey.FIELD_PATTERN)
    private String targetType = "ALL_ORGS";

    @Schema(description = "目标机构，必须属于发布者授权范围")
    @Size(max = 100, groups = PeachGroup.InsertGroup.class, message = ValidationMessageKey.COLLECTION_SIZE)
    private List<@NotBlank(groups = PeachGroup.InsertGroup.class,
            message = ValidationMessageKey.FIELD_REQUIRED) String> orgIds;

    @Schema(description = "目标角色编码，按目标机构解析")
    @Size(max = 100, groups = PeachGroup.InsertGroup.class, message = ValidationMessageKey.COLLECTION_SIZE)
    private List<@NotBlank(groups = PeachGroup.InsertGroup.class,
            message = ValidationMessageKey.FIELD_REQUIRED) String> roleCodes;
}
