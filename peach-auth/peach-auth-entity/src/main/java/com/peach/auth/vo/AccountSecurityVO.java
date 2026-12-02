package com.peach.auth.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;

/**
 * 安全流程数据库专用投影，不作为接口响应。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
@Getter
@Setter
public class AccountSecurityVO {
    private String userId;
    private String userCode;
    private String status;
    @JsonIgnore
    private String password;
    @JsonIgnore
    private String email;
    @JsonIgnore
    private String mobilePhone;
    @JsonIgnore
    private Long authVersion;
    private Integer emailVerified;
    private Integer mobileVerified;
    private Integer emailLoginEnabled;
    private Integer mobileLoginEnabled;
}
