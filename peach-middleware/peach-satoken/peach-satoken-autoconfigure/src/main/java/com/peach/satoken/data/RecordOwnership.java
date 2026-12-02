package com.peach.satoken.data;

import java.io.Serializable;

/**
 * 业务模块提供的真实记录归属，不能直接复制客户端的归属声明。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
public record RecordOwnership(String tenantId, String orgId, String orgPath, String ownerId)
        implements Serializable {
}
