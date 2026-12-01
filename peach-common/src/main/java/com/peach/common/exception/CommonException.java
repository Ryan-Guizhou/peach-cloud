package com.peach.common.exception;

import com.peach.common.response.StatusEnum;
import com.peach.common.util.StringUtil;
import com.peach.common.util.language.MultiLanguage;

import java.util.Optional;

/**
 * 携带消息和语言的运行时异常。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/11 10:28
 */
public class CommonException extends RuntimeException {

    private final String msg;

    private final String language;


    /**
     * 使用消息和语言构造通用异常。
     *
     * @param message 异常消息
     * @param language 语言标识
     */
    public CommonException(String message,String language) {
        super(message);
        this.msg = message;
        this.language = language;
    }

    /**
     * 从状态枚举取消息，并按指定语言构造通用异常。
     *
     * @param statusEnum 状态枚举
     * @param language 语言标识
     */
    public CommonException(StatusEnum statusEnum, String language) {
        super(statusEnum.getMessage());
        this.msg = statusEnum.getMessage();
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
