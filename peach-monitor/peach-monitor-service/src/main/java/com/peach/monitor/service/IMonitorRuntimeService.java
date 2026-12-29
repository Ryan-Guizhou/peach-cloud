package com.peach.monitor.service;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.monitor.entity.monitor.MonitorSnapshotDTO;

import jakarta.validation.constraints.NotNull;

/**
 * IMonitorRuntime服务类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */

public interface IMonitorRuntimeService {

    /**
     * 采集指定范围的运行时指标。
     *
     * @return 运行指标快照
     */
    MonitorSnapshotDTO snapshot();

    /**
     * 按页签采集详情，未指定时保持原快照语义。
     *
     * @param section 采集范围
     * @return 运行指标快照
     */
    MonitorSnapshotDTO snapshot(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) String section);
}
