package com.peach.fileservice.common;

import com.peach.common.constant.ServicePathConstant;

/**
 * 文件API常量。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
public final class FileApiConstant {

    public static final String ROOT = ServicePathConstant.FILE_ROOT;

    /**
     * 文件服务内部接口的公共路径。
     */
    public static final String INTERNAL_PREFIX = ROOT + "/internal";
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

    /**
     * 外部文件接口的公共路径。
     */
    public static final String EXTERNAL_PREFIX = ROOT + "/external";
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

    public static final String HEALTH = "/health";
    public static final String INSTANCE_ID_BUCKET_EXISTS = "/{instanceId}/bucket-exists";
    public static final String INSTANCE_ID_OBJECT_EXISTS = "/{instanceId}/object-exists";
    public static final String INSTANCE_ID_LIST = "/{instanceId}/list";
    public static final String INSTANCE_ID_STAT = "/{instanceId}/stat";
    public static final String INSTANCE_ID_UPLOAD = "/{instanceId}/upload";
    public static final String INSTANCE_ID_MKDIR = "/{instanceId}/mkdir";
    public static final String INSTANCE_ID_DELETE_OBJECT = "/{instanceId}/delete-object";
    public static final String INSTANCE_ID_DELETE_DIRECTORY = "/{instanceId}/delete-directory";
    public static final String INSTANCE_ID = "/{instanceId}";
    public static final String INSTANCE_ID_ENABLE = "/{instanceId}/enable";
    public static final String INSTANCE_ID_DISABLE = "/{instanceId}/disable";
    public static final String TEST_CONNECTION = "/testConnection";
    public static final String LIST = "/list";
    public static final String LIST_ENABLED = "/listEnabled";
    public static final String UPLOAD_CHECK = "/upload/check";
    public static final String UPLOAD = "/upload";
    public static final String FILE_ID = "/{fileId}";
    public static final String FILE_ID_URL = FILE_ID + "/url";
    public static final String PAGE_LIST = "/pageList";
    public static final String FILE_ID_RESTORE = "/{fileId}/restore";
    public static final String INIT = "/init";
    public static final String PART_URL = "/part-url";
    public static final String COMPLETE = "/complete";
    public static final String ABORT_SESSION_ID = "/abort/{sessionId}";
    public static final String INTERNAL_MULTIPART_PREFIX = INTERNAL_PREFIX + "/multipart";
    public static final String SHA256 = "/sha256";

    private FileApiConstant() {
    }
}
