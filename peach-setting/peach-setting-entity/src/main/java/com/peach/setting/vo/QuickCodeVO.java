package com.peach.setting.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import com.peach.setting.entity.QuickCodeDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 业务参数维护视图，供管理员调整类型、默认值和读取范围。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:32
 */
@Data
@Schema(description = "业务参数维护视图")
@EqualsAndHashCode(callSuper = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class QuickCodeVO extends QuickCodeDO implements java.io.Serializable {
    @java.io.Serial
    private static final long serialVersionUID = 733134612649802771L;
}
