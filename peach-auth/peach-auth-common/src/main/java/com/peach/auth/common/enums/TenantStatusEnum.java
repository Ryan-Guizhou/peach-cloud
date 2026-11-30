package com.peach.auth.common.enums;

import com.peach.common.util.StringUtil;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 租户状态枚举。
 *
 * <p>状态流转参考：PENDING → ACTIVE → SUSPENDED → CLOSED</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/30 10:03
 */
public enum TenantStatusEnum {


    PENDING("PENDING", "待激活"),

    ACTIVE("ACTIVE", "正常"),

    SUSPENDED("SUSPENDED", "已暂停"),

    CLOSED("CLOSED", "已关闭"),
    ;

    /**
     * 状态编码（对外传输/存储使用）
     */
    private final String code;

    /**
     * 状态描述（展示使用）
     */
    private final String value;

    /**
     * code -> 枚举 的缓存，避免每次 values() 拷贝与全量遍历
     */
    private static final Map<String, TenantStatusEnum> CODE_MAP =
            Arrays.stream(values())
                    .collect(Collectors.toMap(TenantStatusEnum::getCode, Function.identity()));

    /**
     * value -> 枚举 的缓存
     */
    private static final Map<String, TenantStatusEnum> VALUE_MAP =
            Arrays.stream(values())
                    .collect(Collectors.toMap(TenantStatusEnum::getValue, Function.identity()));

    TenantStatusEnum(String code, String value) {
        this.code = code;
        this.value = value;
    }

    public String getCode() {
        return code;
    }

    public String getValue() {
        return value;
    }

    /**
     * 根据 code 获取枚举。
     *
     * @param code 状态编码
     * @return 匹配的枚举；code 为空或未匹配时返回 {@code null}
     */
    public static TenantStatusEnum getByCode(String code) {
        if (StringUtil.isBlank(code)) {
            return null;
        }
        return CODE_MAP.get(code);
    }

    /**
     * 根据 code 获取枚举，返回 {@link Optional}，便于链式处理。
     *
     * @param code 状态编码
     * @return 匹配的枚举 Optional
     */
    public static Optional<TenantStatusEnum> findByCode(String code) {
        return Optional.ofNullable(getByCode(code));
    }

    /**
     * 根据展示值获取枚举。
     *
     * @param value 状态描述
     * @return 匹配的枚举；value 为空或未匹配时返回 {@code null}
     */
    public static TenantStatusEnum getByValue(String value) {
        if (StringUtil.isBlank(value)) {
            return null;
        }
        return VALUE_MAP.get(value);
    }

    /**
     * 判断给定 code 是否为合法状态编码。
     *
     * @param code 状态编码
     * @return 合法返回 true
     */
    public static boolean isValidCode(String code) {
        return getByCode(code) != null;
    }
}
