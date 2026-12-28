package com.peach.setting.vo;

import java.io.Serial;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.peach.setting.entity.MultiMessageDO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 多语言文案的管理视图，直接复用持久化字段。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 20:35
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "批量消息VO")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MulitMessageVO extends MultiMessageDO implements Serializable {

    @Serial
    private static final long serialVersionUID = 3976060356183125477L;
}
