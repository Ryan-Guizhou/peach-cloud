package com.peach.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 授权版本的内部持久投影，不作为业务响应输出。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
@Data
@Schema(description = "授权修订持久化投影", hidden = true)
public class SecurityRevisionVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 4315207869926140853L;


    @Schema(description = "权限域稳定键")
    private String domainKey;

    @Schema(description = "持久授权版本")
    private Long authVersion;

    @Schema(description = "权限缓存世代")
    private String generation;

    @Schema(description = "授权修订就绪状态")
    private String state;
}
