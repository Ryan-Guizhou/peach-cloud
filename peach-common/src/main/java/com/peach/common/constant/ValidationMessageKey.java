package com.peach.common.constant;

/**
 * 全平台校验消息的多语言键，取值对应 PEACH_MULTI_MESSAGE 中登记的中英文文案。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/28 21:30
 */
public final class ValidationMessageKey {

    private ValidationMessageKey() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 必填字段缺失。
     */
    public static final String FIELD_REQUIRED = "validation.field.required";

    /**
     * 字段内容超过允许长度。
     */
    public static final String FIELD_LENGTH = "validation.field.length";

    /**
     * 数值超出允许范围。
     */
    public static final String FIELD_RANGE = "validation.field.range";

    /**
     * 取值不符合约定的格式或枚举范围。
     */
    public static final String FIELD_PATTERN = "validation.field.pattern";

    /**
     * 开关类字段取值只能是 0 或 1。
     */
    public static final String FLAG = "validation.flag";

    /**
     * 检索关键字超过允许长度。
     */
    public static final String KEYWORD_LENGTH = "validation.keyword.length";

    /**
     * 批量提交的记录条数超出允许区间。
     */
    public static final String BATCH_COUNT = "validation.batch.count";

    /**
     * 集合元素个数超出允许上限。
     */
    public static final String COLLECTION_SIZE = "validation.collection.size";

    /**
     * 查询列表条数超出允许区间。
     */
    public static final String LIST_LIMIT = "validation.list.limit";

    /**
     * 分页页码非法。
     */
    public static final String PAGE_NUMBER = "validation.page.number";

    /**
     * 分页大小非法。
     */
    public static final String PAGE_SIZE = "validation.page.size";

    /**
     * 请求参数缺失。
     */
    public static final String PARAMETER_REQUIRED = "validation.parameter.required";

    /**
     * 请求参数类型不匹配。
     */
    public static final String PARAMETER_TYPE = "validation.parameter.type";

    /**
     * 请求体格式或字段类型错误。
     */
    public static final String REQUEST_FORMAT = "validation.request.format";

    /**
     * 上传内容超出允许大小。
     */
    public static final String REQUEST_SIZE = "validation.request.size";

    /**
     * 时间区间非法。
     */
    public static final String TIME_RANGE = "validation.time.range";

    /**
     * 文件内容与申报的大小或摘要不一致。
     */
    public static final String FILE_MISMATCH = "validation.file.mismatch";

    /**
     * 文件摘要格式不正确。
     */
    public static final String FILE_DIGEST = "validation.file.digest";

    /**
     * 文件名称无效。
     */
    public static final String FILE_NAME = "validation.file.name";

    /**
     * 文件为空或超出上传大小限制。
     */
    public static final String FILE_SIZE = "validation.file.size";

    /**
     * 分片序号、数量或内容无效。
     */
    public static final String FILE_PART = "validation.file.part";

    /**
     * 上传会话不可用。
     */
    public static final String FILE_SESSION = "validation.file.session";
}
