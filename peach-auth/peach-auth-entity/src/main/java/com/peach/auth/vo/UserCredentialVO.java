package com.peach.auth.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 本地认证专用数据库投影，不作为 REST 响应或通用用户资料返回。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 15:30
 */
@Getter
@Setter
@Schema(description = "本地认证专用凭证投影", hidden = true)
public class UserCredentialVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 3126098743526107849L;


    @Schema(description = "用户业务ID")
    private String userId;

    @JsonIgnore
    @Schema(description = "存储的密码凭证", hidden = true)
    private String password;

    @JsonIgnore
    @Schema(description = "账号授权版本", hidden = true)
    private Long authVersion;
}
