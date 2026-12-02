package com.peach.auth.vo;

import lombok.Data;

/**
 * 授权版本的内部持久投影，不作为业务响应输出。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
@Data
public class SecurityRevisionVO {

    private String domainKey;

    private Long authVersion;

    private String generation;

    private String state;
}
