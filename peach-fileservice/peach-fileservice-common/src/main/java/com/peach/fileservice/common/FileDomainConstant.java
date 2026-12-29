package com.peach.fileservice.common;


/**
 * 文件域常量定义。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/24 15:17
 */
public final class FileDomainConstant {

    /**
     * 前台请求获取存储实例、对象或分片会话锁的最长等待秒数。
     */
    public static final long LOCK_WAIT_SECONDS = 2L;

    /**
     * 后台清理时记录的操作者。
     */
    public static final String SYSTEM_OPERATOR = "system";
    /**
     * 未提供原始文件名时使用的名称。
     */
    public static final String DEFAULT_FILE_NAME = "upload.bin";
    /**
     * 未指定文件用途时的业务类型。
     */
    public static final String DEFAULT_BIZ_TYPE = "common";
    /**
     * 无法识别文件类型时使用的媒体类型。
     */
    public static final String DEFAULT_CONTENT_TYPE = "application/octet-stream";
    /**
     * 存储对象键的层级分隔符。
     */
    public static final String OBJECT_KEY_SEPARATOR = "/";
    /**
     * 对象键日期目录格式。
     */
    public static final String OBJECT_KEY_DATE_PATTERN = "yyyyMMdd";
    /**
     * 业务类型用于对象键前的校验规则。
     */
    public static final String BIZ_TYPE_ALLOWED_PATTERN = "[^a-zA-Z0-9/_-]";
    /**
     * 计算文件内容指纹的 SHA-256 算法名。
     */
    public static final String DIGEST_SHA256_ALGORITHM = "SHA-256";
    /**
     * 兼容文件校验所用的 MD5 算法名。
     */
    public static final String DIGEST_MD5_ALGORITHM = "MD5";
    /**
     * 流式处理文件的缓冲区大小。
     */
    public static final int BUFFER_SIZE = 8192;

    private FileDomainConstant() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 区分正常记录和已标记删除的记录。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/8/12 21:18
     */
    public static final class LogicDelete {

        private LogicDelete() {
        }

        /**
         * 记录仍然有效的删除标记。
         */
        public static final Integer NO = 0;
        /**
         * 记录已逻辑删除的标记。
         */
        public static final Integer YES = 1;
    }

    /**
     * 标识业务文件从上传到删除的生命周期阶段。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/8/12 21:18
     */
    public static final class FileStatus {

        private FileStatus() {
        }

        /**
         * 文件已登记，等待上传。
         */
        public static final String UPLOAD_PENDING = "UPLOAD_PENDING";
        /**
         * 文件可供正常访问。
         */
        public static final String ACTIVE = "ACTIVE";
        /**
         * 文件位于回收站。
         */
        public static final String DELETED = "DELETED";
        /**
         * 文件上传未成功。
         */
        public static final String UPLOAD_FAILED = "UPLOAD_FAILED";
    }

    /**
     * 指示底层对象是否可用或等待物理清理。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/8/12 21:18
     */
    public static final class StorageStatus {

        private StorageStatus() {
        }

        /**
         * 对象内容正在写入存储。
         */
        public static final String UPLOADING = "UPLOADING";
        /**
         * 底层对象已就绪。
         */
        public static final String ACTIVE = "ACTIVE";
        /**
         * 对象等待物理清理。
         */
        public static final String DELETE_PENDING = "DELETE_PENDING";
        /**
         * 底层对象已删除。
         */
        public static final String DELETED = "DELETED";
        /**
         * 底层对象写入失败。
         */
        public static final String UPLOAD_FAILED = "UPLOAD_FAILED";
    }

    /**
     * 区分分片上传会话的进行中和终止状态。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/8/12 21:18
     */
    public static final class SessionStatus {

        private SessionStatus() {
        }

        /**
         * 分片会话已创建。
         */
        public static final String INITIATED = "INITIATED";
        /**
         * 分片会话正在接收数据。
         */
        public static final String UPLOADING = "UPLOADING";
        /**
         * 分片已完成合并。
         */
        public static final String COMPLETED = "COMPLETED";
        /**
         * 上传方主动中止会话。
         */
        public static final String ABORTED = "ABORTED";
        /**
         * 会话已超过有效期。
         */
        public static final String EXPIRED = "EXPIRED";
        /**
         * 会话处理失败。
         */
        public static final String FAILED = "FAILED";
    }
}
