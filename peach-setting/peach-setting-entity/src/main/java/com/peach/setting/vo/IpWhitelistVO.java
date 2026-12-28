package com.peach.setting.vo;

import java.io.Serial;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.peach.setting.entity.IpWhitelistDO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 网关地址白名单的管理视图，直接复用持久化字段。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/12 00:00
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "IP白名单VO")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class IpWhitelistVO extends IpWhitelistDO implements Serializable {

    @Serial
    private static final long serialVersionUID = 6841915403734927528L;
}
