package com.peach.request;


/**
 * DeleteObjectRequest相关类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/16 14:01
 */
public class DeleteObjectRequest extends StorageObjectRequest {

    private DeleteObjectRequest(Builder builder) {
        super(builder);
    }

    public static Builder builder() {
        return new Builder();
    }

    /**
     * 分步收集 DeleteObjectRequest 的构造参数，在 build 时生成实例。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/6/26 11:09
     */
    public static class Builder extends StorageObjectRequest.Builder<Builder> {

        @Override
        protected Builder self() {
            return this;
        }

        @Override
        public DeleteObjectRequest build() {
            validate();
            return new DeleteObjectRequest(this);
        }
    }
}
