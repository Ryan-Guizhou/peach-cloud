package com.peach.request;

/**
 * MoveObjectRequest相关类。
 * 通过 `recursive` 区分文件移动和目录移动。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/17 16:20
 */
public class MoveObjectRequest extends StorageTransferRequest {

    private MoveObjectRequest(Builder builder) {
        super(builder);
    }

    public static Builder builder() {
        return new Builder();
    }

    /**
     * 分步收集 MoveObjectRequest 的构造参数，在 build 时生成实例。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/6/26 11:09
     */
    public static class Builder extends StorageTransferRequest.Builder<Builder> {

        @Override
        protected Builder self() {
            return this;
        }

        @Override
        public MoveObjectRequest build() {
            validate();
            return new MoveObjectRequest(this);
        }
    }
}
