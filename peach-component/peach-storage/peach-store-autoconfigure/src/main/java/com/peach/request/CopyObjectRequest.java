package com.peach.request;

/**
 * CopyObjectRequest相关类。
 * 通过 `recursive` 区分文件拷贝和目录拷贝。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/17 16:20
 */
public class CopyObjectRequest extends StorageTransferRequest {

    private CopyObjectRequest(Builder builder) {
        super(builder);
    }

    public static Builder builder() {
        return new Builder();
    }

    /**
     * 分步收集 CopyObjectRequest 的构造参数，在 build 时生成实例。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/6/26 11:09
     */
    public static class Builder extends StorageTransferRequest.Builder<Builder> {
        @Override
        protected Builder self() { return this; }
        @Override
        public CopyObjectRequest build() { validate(); return new CopyObjectRequest(this); }
    }
}
