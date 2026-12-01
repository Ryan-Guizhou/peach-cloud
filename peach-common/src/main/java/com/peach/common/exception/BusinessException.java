package com.peach.common.exception;

import com.peach.common.response.StatusEnum;
import com.peach.common.util.StringUtil;
import com.peach.common.util.language.MultiLanguage;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Optional;

/**
 * 业务失败时抛出的运行时异常，携带状态码、消息和语言。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/11 9:39
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class BusinessException extends RuntimeException {

    private final String code;

    private final String msg;

    private final String language;

    /**
     * 未指定语言时使用的默认语言。
     */
    private static final String DEFAULT_LANGUAGE = "zh-CN";

    /**
     * 使用默认业务失败码和中文语言构造业务异常。
     *
     * @param message 异常消息
     */
    public BusinessException(String message) {
        super(message);
        this.code = StatusEnum.BUSINESS_FAIL_CODE.getCode();
        this.msg = message;
        this.language = DEFAULT_LANGUAGE;
    }

    /**
     * 使用数字状态码和中文语言构造业务异常。
     *
     * @param code 状态码
     * @param message 异常消息
     */
    public BusinessException(Integer code ,String message) {
        super(message);
        this.code = String.valueOf(code);
        this.msg = message;
        this.language = DEFAULT_LANGUAGE;
    }

    /**
     * 使用默认业务失败码，并按指定语言构造业务异常。
     *
     * @param message 异常消息
     * @param language 语言标识
     */
    public BusinessException(String message,String language) {
        super(message);
        this.code = StatusEnum.BUSINESS_FAIL_CODE.getCode();
        this.msg = message;
        this.language = language;
    }

    /**
     * 从状态枚举取状态码和消息，并按指定语言构造业务异常。
     *
     * @param statusEnum 状态枚举
     * @param language 语言标识
     */
    public BusinessException(StatusEnum statusEnum,String language) {
        super(statusEnum.getMessage());
        this.code = statusEnum.getCode();
        this.msg = statusEnum.getMessage();
        this.language = language;
    }

    /**
     * 使用指定状态码、消息和语言构造业务异常。
     *
     * @param code 状态码
     * @param message 异常消息
     * @param language 语言标识
     */
    public BusinessException(String code, String message,String language) {
        super(message);
        this.code = code;
        this.msg = message;
        this.language = language;
    }

    @Override
    public String toString(){
        return Optional.ofNullable(language)
                .filter(StringUtil::isNotBlank)
                .map(lang -> MultiLanguage.getExceptionMultiLanguage(msg, lang))
                .orElse(msg);
    }


}
