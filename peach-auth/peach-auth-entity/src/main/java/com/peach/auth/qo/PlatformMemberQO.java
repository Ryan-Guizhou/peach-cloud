package com.peach.auth.qo;

import com.peach.common.PeachEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;

/**
 * 平台成员查询条件。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 18:10
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "平台成员查询")
public class PlatformMemberQO extends PeachEntity implements Serializable {

    @Serial
    private static final long serialVersionUID = 5641892442961035871L;

    @Size(max = 128, message = "Keyword is too long")
    @Schema(description = "账号或名称关键词")
    private String keyword;
}
