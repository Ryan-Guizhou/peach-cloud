package com.peach.fileservice.common;

/**
 * 文件API常量。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
public final class FileApiConstant {

    /**
     * 文件服务内部接口的公共路径。
     */
    public static final String INTERNAL_PREFIX = "/file/internal";

    /**
     * 外部文件接口的公共路径。
     */
    public static final String EXTERNAL_PREFIX = "/file/external";

    /**
     * 外部上传入口路径。
     */
    public static final String EXTERNAL_UPLOAD = "/upload";

    /**
     * 按摘要访问文件的路径。
     */
    public static final String EXTERNAL_SHA256 = "/tools/sha256";

    /**
     * 按文件标识访问记录的路径。
     */
    public static final String EXTERNAL_FILE_ID = "/{fileId}";

    /**
     * 获取文件访问地址的路径。
     */
    public static final String EXTERNAL_FILE_URL = "/{fileId}/url";

    /**
     * 内部文件工具的接口前缀。
     */
    public static final String INTERNAL_TOOLS_PREFIX = INTERNAL_PREFIX + "/tools";

    /**
     * 内部对象存储的接口前缀。
     */
    public static final String INTERNAL_STORAGE_PREFIX = INTERNAL_PREFIX + "/storage";

    /**
     * 存储实例管理的接口前缀。
     */
    public static final String INTERNAL_STORAGE_INSTANCE_PREFIX = INTERNAL_STORAGE_PREFIX + "/instance";

    /**
     * 存储浏览的接口前缀。
     */
    public static final String INTERNAL_STORAGE_BROWSER_PREFIX = INTERNAL_STORAGE_PREFIX + "/browser";

    private FileApiConstant() {
        throw new IllegalStateException("Utility class");
    }
}
