package com.peach.auth.dto;

import java.io.Serial;

import com.peach.common.PeachGroup;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.Serializable;

/**
 * 机构DTO。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/7/8 14:10
 */
@Data
@Schema(description = "机构DTO")
public class OrganizationDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = -8686817700851458692L;

    @Schema(description = "机构ID")
    @NotBlank(message = "Organization id must not be blank", groups = {PeachGroup.UpdateGroup.class})
    private String orgId;

    @Schema(description = "租户ID")
    @NotBlank(message = "Tenant id must not be blank", groups = {PeachGroup.InsertGroup.class})
    private String tenantId;

    @Schema(description = "机构编码")
    @NotBlank(message = "Organization code must not be blank", groups = {PeachGroup.InsertGroup.class})
    @Size(max = 64, message = "Organization code must not exceed 64 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String orgCode;

    @Schema(description = "机构名称")
    @NotBlank(message = "Organization name must not be blank", groups = {PeachGroup.InsertGroup.class})
    @Size(max = 128, message = "Organization name must not exceed 128 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String orgName;

    @Schema(description = "状态")
    @Size(max = 16, message = "Status must not exceed 16 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String status;

    @Schema(description = "排序")
    private Integer sortNum;

    @Schema(description = "是否删除")
    private Integer isDelete;
}
