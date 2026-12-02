package com.peach.auth.qo;

import com.peach.common.PeachEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;

/**
 * 全局目录查询条件。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "全局目录查询")
public class PlatformCatalogQO extends PeachEntity implements Serializable {

    @Serial
    private static final long serialVersionUID = 6010475200162218313L;

    @Size(max = 128)
    @Schema(description = "编码或名称")
    private String keyword;

    @Pattern(regexp = "PLATFORM|TENANT|SHARED")
    @Schema(description = "定义范围")
    private String scope;

    @Size(max = 32)
    @Schema(description = "所属功能ID，资源查询使用")
    private String funcId;
}
