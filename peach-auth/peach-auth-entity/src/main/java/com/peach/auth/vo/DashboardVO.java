package com.peach.auth.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 工作台统计结果，仅返回汇总数据。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/25 21:10
 */
@Data
@Schema(description = "工作台概览")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DashboardVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 6526861881970461284L;

    @Schema(description = "当前人数")
    private long users;

    @Schema(description = "本期新增人数")
    private long newUsers;

    @Schema(description = "上期新增人数")
    private long previousNewUsers;

    @Schema(description = "本期浏览量")
    private long views;

    @Schema(description = "上期浏览量")
    private long previousViews;

    @Schema(description = "本期去重访客")
    private long visitors;

    @Schema(description = "本范围首次记录日期")
    private String firstDay;

    @Schema(description = "每日趋势")
    private List<DashboardDayVO> days;
}
