package com.peach.auth.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.peach.auth.entity.TenantDO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 租户查询返回视图，字段来自租户主表。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/21 17:14
 */
@Data
@Schema(description = "租户返回视图")
@EqualsAndHashCode(callSuper = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TenantVO extends TenantDO implements Serializable {

    @Serial
    private static final long serialVersionUID = 5928473610592847361L;

    @Schema(description = "初始化步骤，仅租户详情返回")
    private List<TenantInitTaskVO> initTasks;

    @Schema(description = "平台运营视图的固定脱敏联系电话")
    private String contactPhoneMasked;

    @Schema(description = "平台运营视图的固定脱敏联系邮箱")
    private String contactEmailMasked;
}
