package com.peach.auth.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 单日浏览与新增人数。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/25 21:10
 */
@Data
@Schema(description = "每日工作台指标")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DashboardDayVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 4619186128867005293L;

    @Schema(description = "日期")
    private String day;

    @Schema(description = "新增人数")
    private long newUsers;

    @Schema(description = "浏览量，首次采集前为空")
    private Long views;

    @Schema(description = "去重访客，首次采集前为空")
    private Long visitors;
}
