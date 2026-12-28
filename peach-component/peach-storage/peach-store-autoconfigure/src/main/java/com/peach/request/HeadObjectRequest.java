package com.peach.request;

/**
 * HeadObjectRequest相关类。
 * 该请求仅表达“读取对象元信息”，不包含下载语义，适合作为统一的 `head/stat` 查询模型。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/18 14:15
 */
public class HeadObjectRequest extends StorageObjectRequest {

    private HeadObjectRequest(Builder builder) {
        super(builder);
    }

    public static Builder builder() {
        return new Builder();
    }

    /**
     * 分步收集 HeadObjectRequest 的构造参数，在 build 时生成实例。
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
        public HeadObjectRequest build() {
            validate();
            return new HeadObjectRequest(this);
        }
    }
}
