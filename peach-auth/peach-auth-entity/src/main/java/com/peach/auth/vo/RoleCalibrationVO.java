package com.peach.auth.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 只读授权校准差异；只有后续授权保存才修改数据库。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 21:00
 */
@Data
@Schema(description = "角色授权校准结果")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RoleCalibrationVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1203948576120394857L;

    @Schema(description = "将被移除的功能编码")
    private List<String> removedFuncCodes;

    @Schema(description = "将被移除的资源键")
    private List<String> removedResourceKeys;
}
