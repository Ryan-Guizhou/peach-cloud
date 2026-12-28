package com.peach.request;

import com.peach.enums.StorageResultCode;
import com.peach.exception.StorageException;

import java.util.ArrayList;
import java.util.List;

/**
 * BatchDeleteObjectsRequest相关类。
 * 当前用于删除同一 bucket 下的多个对象 key。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/17 16:20
 */
public class BatchDeleteObjectsRequest {

    /**
     * 目标 bucket 名称；为空时使用 provider 默认 bucket。
     */
    private final String bucketName;

    /**
     * 需要删除的对象 key 集合。
     */
    private final List<String> objectKeys;

    /**
     * 是否启用静默删除模式。
     */
    private final boolean quiet;

    /**
     * 保存本批次待删除的对象。
     *
     * @param builder 构造参数
     */
    private BatchDeleteObjectsRequest(Builder builder) {
        this.bucketName = builder.bucketName;
        this.objectKeys = List.copyOf(builder.objectKeys);
        this.quiet = builder.quiet;
    }

    public String getBucketName() { return bucketName; }

    /**
     * 获取需要删除的对象 key 集合。
     *
     * @return 对象 key 集合
     */
    public List<String> getObjectKeys() { return objectKeys; }

    /**
     * 判断是否启用静默模式。
     *
     * @return true 表示启用静默模式
     */
    public boolean isQuiet() { return quiet; }

    public static Builder builder() { return new Builder(); }

    /**
     * 分步收集 BatchDeleteObjectsRequest 的构造参数，在 build 时生成实例。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/6/26 11:09
     */
    public static class Builder {
        private String bucketName;
        private List<String> objectKeys = new ArrayList<>();
        private boolean quiet;

        public Builder bucketName(String bucketName) { this.bucketName = bucketName; return this; }
        public Builder objectKeys(List<String> objectKeys) { this.objectKeys = objectKeys == null ? new ArrayList<String>() : new ArrayList<>(objectKeys); return this; }
        public Builder addObjectKey(String objectKey) { this.objectKeys.add(objectKey); return this; }
        public Builder quiet(boolean quiet) { this.quiet = quiet; return this; }

        public BatchDeleteObjectsRequest build() {
            validate();
            return new BatchDeleteObjectsRequest(this);
        }

        /**
         * 检查批量删除的目标集合。
         *
         * @throws StorageException 存储访问失败
         */
        private void validate() {
            if (objectKeys == null || objectKeys.isEmpty()) {
                throw new StorageException(StorageResultCode.BAD_REQUEST, "Object keys must not be empty");
            }
            for (String objectKey : objectKeys) {
                if (objectKey == null || objectKey.isBlank()) {
                    throw new StorageException(StorageResultCode.BAD_REQUEST, "Object key must not be blank");
                }
            }
        }
    }
}
