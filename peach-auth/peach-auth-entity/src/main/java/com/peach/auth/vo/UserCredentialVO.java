package com.peach.auth.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;

/**
 * 本地认证专用数据库投影，不作为 REST 响应或通用用户资料返回。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 15:30
 */
@Getter
@Setter
public class UserCredentialVO {

    private String userId;

    @JsonIgnore
    private String password;

    @JsonIgnore
    private Long authVersion;
}
