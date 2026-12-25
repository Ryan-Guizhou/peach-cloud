package com.peach.setting.dto;

import java.io.Serial;

import com.peach.setting.common.enums.NoticeGroup;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;
import java.util.List;

/**
 * 通知发布DTO。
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
    @NotBlank(groups = {NoticeGroup.PublishGroup.class}, message = "通知ID不能为空")
    private String id;

    @Schema(description = "接收人ID列表")
    private List<String> receiverIdList;

    @Schema(description = "受众类型：ALL_ORGS、ORGS、ROLES")
    @NotBlank(groups = NoticeGroup.PublishGroup.class, message = "Notice audience type is required")
    @jakarta.validation.constraints.Pattern(regexp = "ALL_ORGS|ORGS|ROLES", groups = NoticeGroup.PublishGroup.class,
            message = "Invalid notice audience type")
    private String targetType = "ALL_ORGS";

    @Schema(description = "目标机构，必须属于发布者授权范围")
    @jakarta.validation.constraints.Size(max = 100, groups = NoticeGroup.PublishGroup.class,
            message = "Too many organizations")
    private List<@NotBlank(groups = NoticeGroup.PublishGroup.class, message = "Organization id is required") String> orgIds;

    @Schema(description = "目标角色编码，按目标机构解析")
    @jakarta.validation.constraints.Size(max = 100, groups = NoticeGroup.PublishGroup.class,
            message = "Too many roles")
    private List<@NotBlank(groups = NoticeGroup.PublishGroup.class, message = "Role code is required") String> roleCodes;
}

