package com.peach.scheduled.external;

import com.peach.common.response.Response;
import com.peach.scheduled.dto.ExecutionClaimDTO;
import com.peach.scheduler.transport.ExecutionLeaseClient;

/**
 * Feign执行Lease客户端。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:42
 */
public class FeignExecutionLeaseClient implements ExecutionLeaseClient {
    private final SchedulerExecutionExternalClient client;

    /**
     * 创建实例。
     *
     * @param client client。
     */
    public FeignExecutionLeaseClient(SchedulerExecutionExternalClient client) {
        this.client = client;
    }

    @Override
    public boolean claim(String executionId, String executorInstance) {
        ExecutionClaimDTO request = new ExecutionClaimDTO();
        request.setExecutorInstance(executorInstance);
        Response response = SchedulerInternalCall.invoke(() -> client.claim(executionId, request));
        if (response == null || response.getCode() == null || !response.isSuccess()) {
            throw new IllegalStateException("Scheduler execution claim was not acknowledged, executionId=" + executionId);
        }
        Object data = response.getData();
        if (data instanceof Boolean claimed) {
            return claimed;
        }
        if (data instanceof String value && ("true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value))) {
            return Boolean.parseBoolean(value);
        }
        throw new IllegalStateException("Invalid scheduler claim response, executionId=" + executionId);
    }
}
