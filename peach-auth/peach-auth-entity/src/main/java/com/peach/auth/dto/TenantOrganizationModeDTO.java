package com.peach.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;

/**
 * 企业机构模式迁移命令，存在不兼容引用时必须先处理，不能自动扩权。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 21:00
 */
@Data
@Schema(description = "企业机构模式迁移")
public class TenantOrganizationModeDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 718326490112630185L;

    @Schema(description = "当前企业记录版本")
    @NotNull
    private Long version;

    @Schema(description = "目标模式NONE、FLAT、TREE")
    @NotNull
    @Pattern(regexp = "NONE|FLAT|TREE")
    private String orgMode;

    @Schema(description = "确认旧会话失效且不自动迁移业务归属")
    private boolean confirmed;
}
