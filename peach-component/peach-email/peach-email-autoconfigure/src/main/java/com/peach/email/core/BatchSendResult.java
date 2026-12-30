package com.peach.email.core;

import java.util.List;

/**
 * 批量发送结果，按收件人逐条记录。
 *
 * <p>批量发送不追求全成全败：单个收件人被服务端拒绝时，其余收件人仍应完成投递。
 * 调用方据此决定哪些地址需要修正或补发。</p>
 *
 * @param total 请求投递的收件人数量
 * @param results 逐收件人结果，顺序与请求一致
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 17:30
 */
public record BatchSendResult(int total, List<RecipientResult> results) {

    /**
     * 单个收件人的投递结果。
     *
     * @param recipient 收件人地址
     * @param result 该收件人的发送结果
     */
    public record RecipientResult(String recipient, SendResult result) {
    }

    /**
     * 获取成功投递的收件人数量。
     *
     * @return 成功数量
     */
    public long successCount() {
        return results.stream().filter(item -> item.result().isSuccess()).count();
    }

    /**
     * 获取失败投递的收件人数量。
     *
     * @return 失败数量
     */
    public long failureCount() {
        return total - successCount();
    }

    /**
     * 判断是否全部投递成功。
     *
     * @return 没有任何失败时返回 {@code true}
     */
    public boolean allSucceeded() {
        return failureCount() == 0;
    }

    /**
     * 获取失败收件人的结果，便于补发或人工核查。
     *
     * @return 失败的逐收件人结果
     */
    public List<RecipientResult> failures() {
        return results.stream().filter(item -> !item.result().isSuccess()).toList();
    }
}
