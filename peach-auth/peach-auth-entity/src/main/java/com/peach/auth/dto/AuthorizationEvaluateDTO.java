package com.peach.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;

/**
 * 受保护授权编译请求，身份仅来自当前可信会话。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Data
@Schema(description = "授权编译请求")
public class AuthorizationEvaluateDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 86091534271309283L;
    @NotBlank
    @Size(max = 64)
    @Schema(description = "注册业务对象")
    private String businessCode;
    @NotBlank
    @Size(max = 64)
    @Schema(description = "注册操作")
    private String operationCode;
}
