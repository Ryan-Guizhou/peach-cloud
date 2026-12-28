package com.peach.request;


/**
 * 下载对象请求。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/16 14:01
 */
public class DownloadObjectRequest extends StorageObjectRequest {

    private DownloadObjectRequest(Builder builder) {
        super(builder);
    }

    public static Builder builder() {
        return new Builder();
    }

    /**
     * 分步收集 DownloadObjectRequest 的构造参数，在 build 时生成实例。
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
        public DownloadObjectRequest build() {
            validate();
            return new DownloadObjectRequest(this);
        }
    }
}
