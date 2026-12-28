package com.peach.log.qo;

import java.io.Serial;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.PageQuery;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 用户操作日志查询参数。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/12 22:50
  */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "用户操作日志查询参数")
public class UserOperLogQO extends PageQuery implements Serializable {

    @Serial
    private static final long serialVersionUID = 1133878252981634479L;

    @Schema(description = "操作类型编码")
    @Size(max = 50, message = ValidationMessageKey.FIELD_LENGTH)
    private String optTypeCode;

    @Schema(description = "模块编码")
    @Size(max = 50, message = ValidationMessageKey.FIELD_LENGTH)
    private String moduleCode;

    @Schema(description = "创建人编码")
    @Size(max = 50, message = ValidationMessageKey.FIELD_LENGTH)
    private String creatorCode;

    @Schema(description = "操作人姓名")
    @Size(max = 100, message = ValidationMessageKey.FIELD_LENGTH)
    private String creatorName;

    @Schema(description = "操作级别")
    @Size(max = 20, message = ValidationMessageKey.FIELD_LENGTH)
    private String optLevel;

    @Schema(description = "是否成功")
    @Pattern(regexp = "[YN]?", message = ValidationMessageKey.REQUEST_FORMAT)
    private String isSuccess;

    @Schema(description = "请求路径")
    @Size(max = 500, message = ValidationMessageKey.FIELD_LENGTH)
    private String requestUri;

    @Schema(description = "请求方式")
    @Size(max = 10, message = ValidationMessageKey.FIELD_LENGTH)
    private String requestMethod;
}
