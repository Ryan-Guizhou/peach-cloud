package com.peach.scheduled.external;

import com.peach.common.response.Response;
import com.peach.common.response.StatusEnum;

import java.util.function.Supplier;

/**
 * 调度内部调用仅在服务鉴权明确拒绝时重试一次，让 Feign 重新获取后台任务的服务凭证。
 *
 * @Author Peach
 * @Version 1.0.0
 * @CreateTime 2026/12/30
 */
final class SchedulerInternalCall {

    private SchedulerInternalCall() {
    }

    static Response invoke(Supplier<Response> request) {
        Response response = request.get();
        if (response != null && StatusEnum.UNAUTHORIZED.getCode().equals(response.getCode())) {
            return request.get();
        }
        return response;
    }
}
