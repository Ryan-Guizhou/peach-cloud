package com.peach.setting.dto;

import java.io.Serial;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.setting.group.IpWhitelistGroup;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;

/**
 * IP 白名单维护命令，新增要求 IP 地址，更新只要求主键。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/12 00:00
 */
@Data
@Schema(description = "IP 白名单维护参数")
public class IpWhitelistDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = -5454457856425869542L;

    @Schema(description = "主键ID")
    @NotBlank(groups = {IpWhitelistGroup.UpdateGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String id;

    @Schema(description = "IP地址")
    @NotBlank(groups = {IpWhitelistGroup.InsertGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String ipAddress;

    @Schema(description = "IP说明")
    private String ipDesc;

    @Schema(description = "状态，1启用，0禁用")
    private Integer status;

    @Schema(description = "机构ID")
    private String orgId;
}
