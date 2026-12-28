package com.peach.request;

import com.peach.enums.StorageResultCode;
import com.peach.exception.StorageException;

/**
 * 中止分片上传请求。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/18 14:15
 */
public class AbortMultipartUploadRequest extends StorageObjectRequest {

    /**
     * 分片上传会话标识。
     */
    private final String uploadId;

    private AbortMultipartUploadRequest(Builder builder) {
        super(builder);
        this.uploadId = builder.uploadId;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String getUploadId() {
        return uploadId;
    }

    /**
     * 分步收集 AbortMultipartUploadRequest 的构造参数，在 build 时生成实例。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/6/26 11:09
     */
    public static class Builder extends StorageObjectRequest.Builder<Builder> {

        private String uploadId;

        public Builder uploadId(String uploadId) {
            this.uploadId = uploadId;
            return this;
        }

        @Override
        protected Builder self() {
            return this;
        }

        @Override
        public AbortMultipartUploadRequest build() {
            validate();
            if (uploadId == null || uploadId.isBlank()) {
                throw new StorageException(StorageResultCode.BAD_REQUEST, "Upload id must not be blank");
            }
            return new AbortMultipartUploadRequest(this);
        }
    }
}
